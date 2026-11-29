package com.example.ui.navigation

import android.app.Application
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Analytics
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SportsVolleyball
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import coil.compose.AsyncImage
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CoachSessionAccountInfo
import com.example.ui.screens.CourtScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HeatmapsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LineupsScreen
import com.example.ui.screens.LiveMatchScreen
import com.example.ui.screens.MatchesScreen
import com.example.ui.screens.MoreMenuScreen
import com.example.ui.screens.PlayerDetailScreen
import com.example.ui.screens.PlayersScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReportsScreen
import com.example.ui.screens.RotationsScreen
import com.example.ui.screens.ScoutingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TacticalBoardScreen
import com.example.ui.screens.TeamsScreen
import com.example.ui.screens.TrainingsScreen
import com.example.ui.theme.VolleyPulseTheme
import com.example.ui.viewmodel.LiveMatchViewModel
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.SessionViewModel
import com.google.firebase.auth.FirebaseUser

private data class BottomNavItem(
  val route: String,
  val label: String,
  val icon: ImageVector,
)

@Composable
fun VolleyPulseApp(sessionViewModel: SessionViewModel = viewModel()) {
  val currentUser by sessionViewModel.currentUser.collectAsStateWithLifecycle()
  val isSigningIn by sessionViewModel.isSigningIn.collectAsStateWithLifecycle()
  val authError by sessionViewModel.authError.collectAsStateWithLifecycle()
  val activityContext = LocalContext.current

  val user = currentUser
  if (user == null) {
    VolleyPulseTheme(darkTheme = true) {
      AuthScreen(
        isSigningIn = isSigningIn,
        authError = authError,
        onAttemptAutoSignIn = { sessionViewModel.attemptSilentSignIn(activityContext) },
        onGoogleSignInClick = { sessionViewModel.signInWithGoogle(activityContext) },
        onEmailSignInClick = sessionViewModel::signInWithEmail,
        onEmailSignUpClick = sessionViewModel::signUpWithEmail,
        onPasswordResetClick = sessionViewModel::sendPasswordResetEmail,
        onDismissError = sessionViewModel::clearAuthError,
      )
    }
  } else {
    key(user.uid) {
      AuthenticatedVolleyPulseApp(
        user = user,
        sessionViewModel = sessionViewModel,
        mainViewModel = viewModel(key = "main_${user.uid}"),
      )
    }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedVolleyPulseApp(
  user: FirebaseUser,
  sessionViewModel: SessionViewModel,
  mainViewModel: MainViewModel,
) {
  val activityContext = LocalContext.current
  val prefs by mainViewModel.userPreferences.collectAsStateWithLifecycle()
  val allTeams by mainViewModel.allTeams.collectAsStateWithLifecycle()
  val activeTeam by mainViewModel.activeTeam.collectAsStateWithLifecycle()
  val activePlayers by mainViewModel.activePlayers.collectAsStateWithLifecycle()
  val allPlayers by mainViewModel.allPlayers.collectAsStateWithLifecycle()
  val activeFormations by mainViewModel.activeFormations.collectAsStateWithLifecycle()
  val activeMatches by mainViewModel.activeMatches.collectAsStateWithLifecycle()
  val allMatches by mainViewModel.allMatches.collectAsStateWithLifecycle()
  val allSets by mainViewModel.allSets.collectAsStateWithLifecycle()
  val activeEvents by mainViewModel.activeEvents.collectAsStateWithLifecycle()
  val allEvents by mainViewModel.allEvents.collectAsStateWithLifecycle()
  val allSubs by mainViewModel.allSubstitutions.collectAsStateWithLifecycle()
  val allLiberos by mainViewModel.allLiberoReplacements.collectAsStateWithLifecycle()
  val scoutingReports by mainViewModel.activeScoutingReports.collectAsStateWithLifecycle()
  val tacticalPlays by mainViewModel.activeTacticalPlays.collectAsStateWithLifecycle()
  val activeTrainings by mainViewModel.activeTrainings.collectAsStateWithLifecycle()
  val allDrills by mainViewModel.allDrills.collectAsStateWithLifecycle()
  val teamStats by mainViewModel.teamStats.collectAsStateWithLifecycle()
  val rotationStats by mainViewModel.rotationStats.collectAsStateWithLifecycle()
  val playerStatsMap by mainViewModel.playerStatsMap.collectAsStateWithLifecycle()
  val courtState by mainViewModel.courtState.collectAsStateWithLifecycle()

  val cloudProfileState by sessionViewModel.cloudProfileState.collectAsStateWithLifecycle()
  val cloudBackupsState by sessionViewModel.cloudBackupsState.collectAsStateWithLifecycle()
  val sessionLogsState by sessionViewModel.sessionLogsState.collectAsStateWithLifecycle()
  val isSyncingCloud by sessionViewModel.isSyncingCloud.collectAsStateWithLifecycle()
  val isSigningOut by sessionViewModel.isSigningOut.collectAsStateWithLifecycle()

  val sessionAccount = remember(user.uid, user.displayName, user.email, user.photoUrl) {
    CoachSessionAccountInfo(
      uid = user.uid,
      displayName = user.displayName.orEmpty(),
      email = user.email.orEmpty(),
      photoUrl = user.photoUrl?.toString(),
    )
  }

  val snackbarHostState = remember { SnackbarHostState() }
  LaunchedEffect(mainViewModel) {
    mainViewModel.uiMessage.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }
  LaunchedEffect(sessionViewModel) {
    sessionViewModel.sessionMessage.collect { msg ->
      snackbarHostState.showSnackbar(msg)
    }
  }

  val navController = rememberNavController()
  val backStackEntry by navController.currentBackStackEntryAsState()
  val currentRoute = backStackEntry?.destination?.route ?: "dashboard"

  val primaryItems = remember {
    listOf(
      BottomNavItem("dashboard", "Inicio", Icons.Default.Home),
      BottomNavItem("court", "Cancha", Icons.Default.GridView),
      BottomNavItem("matches", "Partidos", Icons.Default.SportsVolleyball),
      BottomNavItem("stats", "Stats", Icons.Default.Analytics),
      BottomNavItem("more", "Más", Icons.Default.Menu),
    )
  }

  val isTopLevel = currentRoute in primaryItems.map { it.route }
  val isLiveMatchRoute = currentRoute.startsWith("live_match")
  val isDetailRoute = currentRoute.startsWith("player_detail")

  fun navigateSingleTop(route: String) {
    navController.navigate(route) {
      launchSingleTop = true
      restoreState = true
      if (route in primaryItems.map { it.route }) {
        popUpTo("dashboard") { saveState = true }
      }
    }
  }

  VolleyPulseTheme(darkTheme = prefs.isDarkTheme) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
      val useNavRail = maxWidth >= 600.dp

      Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
          if (!isLiveMatchRoute && !isDetailRoute) {
            CenterAlignedTopAppBar(
              title = {
                Text(
                  text = screenTitleForRoute(currentRoute, activeTeam?.name),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              navigationIcon = {
                if (!isTopLevel) {
                  IconButton(onClick = { navController.popBackStack() }) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
                  }
                }
              },
              actions = {
                if (currentRoute != "profile") {
                  IconButton(
                    onClick = { navigateSingleTop("profile") },
                    modifier = Modifier.testTag("topbar_profile_button"),
                  ) {
                    val avatarUri = prefs.coachPhotoUri ?: sessionAccount.photoUrl
                    if (!avatarUri.isNullOrBlank()) {
                      AsyncImage(
                        model = Uri.parse(avatarUri),
                        contentDescription = "Mi Perfil y Sesión",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                          .size(30.dp)
                          .clip(CircleShape),
                      )
                    } else {
                      Box(
                        modifier = Modifier
                          .size(30.dp)
                          .clip(CircleShape)
                          .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                      ) {
                        Icon(
                          imageVector = Icons.Default.Person,
                          contentDescription = "Mi Perfil y Sesión",
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                }
              },
              colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                containerColor = MaterialTheme.colorScheme.surface,
              ),
            )
          }
        },
        bottomBar = {
          if (!useNavRail && !isLiveMatchRoute && !isDetailRoute) {
            NavigationBar(
              containerColor = MaterialTheme.colorScheme.surface,
            ) {
              primaryItems.forEach { item ->
                NavigationBarItem(
                  selected = currentRoute == item.route,
                  onClick = { navigateSingleTop(item.route) },
                  icon = { Icon(item.icon, contentDescription = item.label) },
                  label = { Text(item.label, maxLines = 1) },
                  modifier = Modifier.testTag("nav_${item.route}"),
                )
              }
            }
          }
        },
      ) { innerPadding ->
        Row(
          modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding),
        ) {
          if (useNavRail && !isLiveMatchRoute) {
            NavigationRail(
              modifier = Modifier
                .fillMaxHeight()
                .verticalScroll(rememberScrollState()),
              containerColor = MaterialTheme.colorScheme.surface,
            ) {
              primaryItems.forEach { item ->
                NavigationRailItem(
                  selected = currentRoute == item.route,
                  onClick = { navigateSingleTop(item.route) },
                  icon = { Icon(item.icon, contentDescription = item.label) },
                  label = { Text(item.label, maxLines = 1) },
                )
              }
            }
          }

          Box(
            modifier = Modifier
              .weight(1f)
              .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter,
          ) {
            NavHost(
              navController = navController,
              startDestination = "dashboard",
              modifier = Modifier
                .widthIn(max = 900.dp)
                .fillMaxSize(),
            ) {
              composable("dashboard") {
                DashboardScreen(
                  activeTeam = activeTeam,
                  allTeams = allTeams,
                  players = activePlayers,
                  matches = activeMatches,
                  events = activeEvents,
                  trainings = activeTrainings,
                  teamStats = teamStats,
                  statsDecimals = prefs.statsDecimals,
                  onNavigateTeams = { navigateSingleTop("teams") },
                  onNavigatePlayers = { navigateSingleTop("players") },
                  onNavigateCourt = { navigateSingleTop("court") },
                  onNavigateLineups = { navigateSingleTop("lineups") },
                  onNavigateMatches = { navigateSingleTop("matches") },
                  onOpenMatch = { id -> navController.navigate("live_match/$id") },
                  onNavigateStats = { navigateSingleTop("stats") },
                  onNavigateTrainings = { navigateSingleTop("trainings") },
                )
              }

              composable("teams") {
                TeamsScreen(
                  teams = allTeams,
                  allPlayers = allPlayers,
                  allMatches = allMatches,
                  allEvents = allEvents,
                  statsDecimals = prefs.statsDecimals,
                  onSaveTeam = mainViewModel::saveTeam,
                  onSetActiveTeam = mainViewModel::setActiveTeam,
                  onDeleteTeam = mainViewModel::deleteTeam,
                )
              }

              composable("players") {
                PlayersScreen(
                  activeTeam = activeTeam,
                  players = activePlayers,
                  playerStatsMap = playerStatsMap,
                  useMetricUnits = prefs.useMetricUnits,
                  statsDecimals = prefs.statsDecimals,
                  onSavePlayer = mainViewModel::savePlayer,
                  onDeletePlayer = mainViewModel::deletePlayer,
                  onOpenPlayerDetail = { id -> navController.navigate("player_detail/$id") },
                  onNavigateTeams = { navigateSingleTop("teams") },
                  onNavigateCompare = { navigateSingleTop("stats_compare") },
                )
              }

              composable(
                route = "player_detail/{playerId}",
                arguments = listOf(navArgument("playerId") { type = NavType.LongType }),
              ) { entry ->
                val playerId = entry.arguments?.getLong("playerId") ?: 0L
                val player = activePlayers.firstOrNull { it.id == playerId } ?: allPlayers.firstOrNull { it.id == playerId }
                PlayerDetailScreen(
                  player = player,
                  events = activeEvents,
                  matches = activeMatches,
                  useMetricUnits = prefs.useMetricUnits,
                  statsDecimals = prefs.statsDecimals,
                  onBack = { navController.popBackStack() },
                  onEditPlayer = mainViewModel::savePlayer,
                  onNavigateCompare = { navigateSingleTop("stats_compare") },
                )
              }

              composable("court") {
                CourtScreen(
                  activeTeam = activeTeam,
                  players = activePlayers,
                  courtState = courtState,
                  showZoneLabels = prefs.showZoneLabelsOnCourt,
                  onAssignPlayerToZone = mainViewModel::assignPlayerToZone,
                  onSwapZones = mainViewModel::swapCourtZones,
                  onRotateClockwise = mainViewModel::rotateCourtClockwise,
                  onRotateCounterClockwise = mainViewModel::rotateCourtCounterClockwise,
                  onSetSetter = mainViewModel::setCourtSetter,
                  onSetCaptain = mainViewModel::setCourtCaptain,
                  onEnterLibero = mainViewModel::enterLiberoOnCourt,
                  onExitLibero = mainViewModel::exitLiberoFromCourt,
                  onSubstitutePlayer = mainViewModel::substituteOnCourt,
                  onApplyFormation = mainViewModel::applyTacticalFormation,
                  onMoveTacticalPosition = mainViewModel::updateTacticalZonePoint,
                  onSaveFormation = { name, isStarter -> mainViewModel.saveFormation(name, isStarter) },
                  onNavigatePlayers = { navigateSingleTop("players") },
                  onNavigateLineups = { navigateSingleTop("lineups") },
                )
              }

              composable("lineups") {
                LineupsScreen(
                  activeTeam = activeTeam,
                  formations = activeFormations,
                  onLoadFormation = mainViewModel::loadFormation,
                  onDeleteFormation = mainViewModel::deleteFormation,
                  onOpenCourt = { navigateSingleTop("court") },
                )
              }

              composable("rotations") {
                RotationsScreen(
                  courtState = courtState,
                  players = activePlayers,
                  rotationStats = rotationStats,
                  statsDecimals = prefs.statsDecimals,
                )
              }

              composable("matches") {
                MatchesScreen(
                  activeTeam = activeTeam,
                  matches = activeMatches,
                  allSets = allSets,
                  prefs = prefs,
                  onCreateMatch = mainViewModel::createMatch,
                  onOpenMatch = { id -> navController.navigate("live_match/$id") },
                  onDeleteMatch = mainViewModel::deleteMatch,
                )
              }

              composable(
                route = "live_match/{matchId}",
                arguments = listOf(navArgument("matchId") { type = NavType.LongType }),
              ) { entry ->
                val matchId = entry.arguments?.getLong("matchId") ?: 0L
                val context = LocalContext.current
                val liveVm: LiveMatchViewModel = viewModel(
                  key = "live_match_$matchId",
                  factory = object : ViewModelProvider.Factory {
                    @Suppress("UNCHECKED_CAST")
                    override fun <T : ViewModel> create(modelClass: Class<T>): T {
                      return LiveMatchViewModel(context.applicationContext as Application, matchId) as T
                    }
                  },
                )
                LaunchedEffect(liveVm) {
                  liveVm.uiMessage.collect { msg -> snackbarHostState.showSnackbar(msg) }
                }
                LiveMatchScreen(
                  teamName = activeTeam?.name ?: "Mi Equipo",
                  viewModel = liveVm,
                  onBack = { navController.popBackStack() },
                )
              }

              composable("stats") {
                StatsScreen(
                  players = activePlayers,
                  matches = activeMatches,
                  allSets = allSets,
                  events = activeEvents,
                  teamStats = teamStats,
                  rotationStats = rotationStats,
                  playerStatsMap = playerStatsMap,
                  statsDecimals = prefs.statsDecimals,
                )
              }

              composable("stats_compare") {
                StatsScreen(
                  players = activePlayers,
                  matches = activeMatches,
                  allSets = allSets,
                  events = activeEvents,
                  teamStats = teamStats,
                  rotationStats = rotationStats,
                  playerStatsMap = playerStatsMap,
                  statsDecimals = prefs.statsDecimals,
                  initialTabCompare = true,
                )
              }

              composable("scouting") {
                ScoutingScreen(
                  activeTeam = activeTeam,
                  reports = scoutingReports,
                  onSaveReport = mainViewModel::saveScoutingReport,
                  onDeleteReport = mainViewModel::deleteScoutingReport,
                )
              }

              composable("heatmaps") {
                HeatmapsScreen(
                  players = activePlayers,
                  matches = activeMatches,
                  events = activeEvents,
                  onExportPng = mainViewModel::exportHeatmapPng,
                )
              }

              composable("tactical_board") {
                TacticalBoardScreen(
                  activeTeam = activeTeam,
                  savedPlays = tacticalPlays,
                  onSavePlay = mainViewModel::saveTacticalPlay,
                  onDuplicatePlay = mainViewModel::duplicateTacticalPlay,
                  onDeletePlay = mainViewModel::deleteTacticalPlay,
                )
              }

              composable("trainings") {
                TrainingsScreen(
                  activeTeam = activeTeam,
                  players = activePlayers,
                  sessions = activeTrainings,
                  allDrills = allDrills,
                  onSaveSession = mainViewModel::saveTrainingSession,
                  onDeleteSession = mainViewModel::deleteTrainingSession,
                  onSaveDrill = mainViewModel::saveDrill,
                  onDeleteDrill = mainViewModel::deleteDrill,
                )
              }

              composable("history") {
                HistoryScreen(
                  teams = allTeams,
                  activeTeam = activeTeam,
                  players = activePlayers,
                  matches = activeMatches,
                  sets = allSets,
                  events = activeEvents,
                  substitutions = allSubs,
                  liberoReplacements = allLiberos,
                  trainings = activeTrainings,
                  onOpenMatch = { id -> navController.navigate("live_match/$id") },
                )
              }

              composable("reports") {
                ReportsScreen(
                  activeTeam = activeTeam,
                  players = activePlayers,
                  matches = activeMatches,
                  sets = allSets,
                  events = activeEvents,
                  scoutingReports = scoutingReports,
                  trainings = activeTrainings,
                  teamStats = teamStats,
                  rotationStats = rotationStats,
                  playerStatsMap = playerStatsMap,
                  statsDecimals = prefs.statsDecimals,
                  onExportPdf = mainViewModel::exportReportPdf,
                  onExportCsv = mainViewModel::exportReportCsv,
                  onExportJson = mainViewModel::exportReportJson,
                  onExportPng = mainViewModel::exportHeatmapPng,
                )
              }

              composable("profile") {
                ProfileScreen(
                  prefs = prefs,
                  sessionAccount = sessionAccount,
                  cloudProfileState = cloudProfileState,
                  cloudBackupsState = cloudBackupsState,
                  sessionLogsState = sessionLogsState,
                  isSyncingCloud = isSyncingCloud,
                  isSigningOut = isSigningOut,
                  onSaveProfile = { name, role, email, phone, bio, photoUri ->
                    sessionViewModel.syncProfileWithCloud(
                      name = name,
                      role = role,
                      email = email,
                      phone = phone,
                      bio = bio,
                      photoUri = photoUri,
                      activeTeamName = activeTeam?.name,
                    )
                  },
                  onBackupToCloud = { sessionViewModel.backupToCloud(activeTeam?.name) },
                  onRestoreCloudBackup = sessionViewModel::restoreFromCloud,
                  onDeleteCloudBackup = sessionViewModel::deleteCloudBackup,
                  onSignOut = { sessionViewModel.signOut(activityContext) },
                )
              }

              composable("settings") {
                SettingsScreen(
                  prefs = prefs,
                  onSaveSettings = mainViewModel::updateSettings,
                  onExportBackup = mainViewModel::exportFullBackup,
                  onRestoreBackup = mainViewModel::restoreFullBackup,
                )
              }

              composable("more") {
                MoreMenuScreen(onNavigate = { route -> navigateSingleTop(route) })
              }
            }
          }
        }
      }
    }
  }
}

private fun screenTitleForRoute(route: String, teamName: String?): String = when (route) {
  "dashboard" -> teamName?.let { "VolleyPulse • $it" } ?: "VolleyPulse"
  "teams" -> "Mi Equipo"
  "players" -> "Jugadores"
  "court" -> "Cancha y Posiciones"
  "lineups" -> "Alineaciones"
  "rotations" -> "Rotaciones R1–R6"
  "matches" -> "Partidos"
  "stats", "stats_compare" -> "Estadísticas"
  "scouting" -> "Scouting"
  "heatmaps" -> "Mapas de Calor"
  "tactical_board" -> "Pizarra Táctica"
  "trainings" -> "Entrenamientos"
  "history" -> "Historial"
  "reports" -> "Reportes"
  "profile" -> "Mi Perfil y Sesión"
  "settings" -> "Configuración"
  "more" -> "Menú VolleyPulse"
  else -> "VolleyPulse"
}
