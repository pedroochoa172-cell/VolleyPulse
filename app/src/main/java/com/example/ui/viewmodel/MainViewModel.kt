package com.example.ui.viewmodel

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.export.BackupManager
import com.example.data.export.ExportManager
import com.example.data.export.ReportDocumentData
import com.example.data.local.AppDatabase
import com.example.data.local.FormationEntity
import com.example.data.local.LiberoReplacementEntity
import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.data.local.MatchSetEntity
import com.example.data.local.PlayerEntity
import com.example.data.local.ScoutingReportEntity
import com.example.data.local.SubstitutionEntity
import com.example.data.local.TacticalPlayEntity
import com.example.data.local.TeamEntity
import com.example.data.local.TrainingDrillEntity
import com.example.data.local.TrainingSessionEntity
import com.example.data.preferences.UserPreferences
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.VolleyPulseRepository
import com.example.domain.logic.CourtActionResult
import com.example.domain.logic.CourtPositionsController
import com.example.domain.logic.CourtState
import com.example.domain.logic.StatsCalculator
import com.example.domain.model.CourtZone
import com.example.domain.model.FormationType
import com.example.domain.model.MatchStatus
import com.example.domain.model.NormalizedPoint
import com.example.domain.model.PlayerStatSummary
import com.example.domain.model.RotationNumber
import com.example.domain.model.RotationStatSummary
import com.example.domain.model.TacticalSystem
import com.example.domain.model.TeamStatSummary
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val db = AppDatabase.getInstance(application)
  val repository = VolleyPulseRepository(db.volleyPulseDao())
  val prefsRepo = UserPreferencesRepository(application)

  private val _uiMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val uiMessage = _uiMessage.asSharedFlow()

  val userPreferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserPreferences())

  val allTeams: StateFlow<List<TeamEntity>> = repository.allTeams
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val activeTeam: StateFlow<TeamEntity?> = allTeams
    .combine(MutableStateFlow(Unit)) { teams, _ ->
      teams.firstOrNull { it.isActive } ?: teams.firstOrNull()
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

  val activePlayers: StateFlow<List<PlayerEntity>> = activeTeam
    .flatMapLatest { team ->
      if (team == null) flowOf(emptyList()) else repository.playersForTeam(team.id)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allPlayers: StateFlow<List<PlayerEntity>> = repository.allPlayers
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val activeFormations: StateFlow<List<FormationEntity>> = activeTeam
    .flatMapLatest { team ->
      if (team == null) flowOf(emptyList()) else repository.formationsForTeam(team.id)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val activeMatches: StateFlow<List<MatchEntity>> = activeTeam
    .flatMapLatest { team ->
      if (team == null) flowOf(emptyList()) else repository.matchesForTeam(team.id)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allMatches: StateFlow<List<MatchEntity>> = repository.allMatches
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allSets: StateFlow<List<MatchSetEntity>> = repository.allSets
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val activeEvents: StateFlow<List<MatchEventEntity>> = activeTeam
    .flatMapLatest { team ->
      if (team == null) flowOf(emptyList()) else repository.eventsForTeam(team.id)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allEvents: StateFlow<List<MatchEventEntity>> = repository.allEvents
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allSubstitutions: StateFlow<List<SubstitutionEntity>> = repository.allSubstitutions
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allLiberoReplacements: StateFlow<List<LiberoReplacementEntity>> = repository.allLiberoReplacements
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val activeScoutingReports: StateFlow<List<ScoutingReportEntity>> = activeTeam
    .flatMapLatest { team ->
      if (team == null) flowOf(emptyList()) else repository.scoutingForTeam(team.id)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val activeTacticalPlays: StateFlow<List<TacticalPlayEntity>> = activeTeam
    .flatMapLatest { team ->
      if (team == null) flowOf(emptyList()) else repository.tacticalPlaysForTeam(team.id)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val activeTrainings: StateFlow<List<TrainingSessionEntity>> = activeTeam
    .flatMapLatest { team ->
      if (team == null) flowOf(emptyList()) else repository.trainingsForTeam(team.id)
    }
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val allDrills: StateFlow<List<TrainingDrillEntity>> = repository.allDrills
    .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  // Aggregated computed stats for active team
  val teamStats: StateFlow<TeamStatSummary> = combine(activeMatches, activeEvents) { matches, events ->
    StatsCalculator.calculateTeamStats(matches, events)
  }.stateIn(
    viewModelScope,
    SharingStarted.WhileSubscribed(5000),
    StatsCalculator.calculateTeamStats(emptyList(), emptyList()),
  )

  val rotationStats: StateFlow<List<RotationStatSummary>> = activeEvents.combine(MutableStateFlow(Unit)) { events, _ ->
    RotationNumber.entries.map { StatsCalculator.calculateRotationStats(it, events) }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

  val playerStatsMap: StateFlow<Map<Long, PlayerStatSummary>> = combine(activePlayers, activeEvents) { players, events ->
    players.associate { it.id to StatsCalculator.calculatePlayerStats(it.id, events) }
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

  // Interactive Court Sandbox State (for Court & Lineups screen)
  private val _courtState = MutableStateFlow(CourtState())
  val courtState: StateFlow<CourtState> = _courtState

  init {
    viewModelScope.launch {
      combine(activeFormations, userPreferences) { formations, prefs ->
        val starting = formations.firstOrNull { it.isStartingLineup } ?: formations.firstOrNull()
        Pair(starting, prefs)
      }.collect { (starting, prefs) ->
        if (starting != null) {
          val decoded = VolleyPulseRepository.decodeCourtState(starting.positionsJson)
          _courtState.value = decoded.copy(
            maxSubsPerSet = prefs.defaultMaxSubsPerSet,
            maxLiberos = prefs.defaultMaxLiberos,
          )
        } else {
          _courtState.value = _courtState.value.copy(
            maxSubsPerSet = prefs.defaultMaxSubsPerSet,
            maxLiberos = prefs.defaultMaxLiberos,
          )
        }
      }
    }
  }

  fun notify(msg: String) {
    _uiMessage.tryEmit(msg)
  }

  // --- Team Management ---
  fun saveTeam(team: TeamEntity) {
    viewModelScope.launch {
      if (team.id == 0L) {
        repository.createTeam(team)
        notify("Equipo '${team.name}' creado")
      } else {
        repository.updateTeam(team)
        notify("Equipo '${team.name}' actualizado")
      }
    }
  }

  fun setActiveTeam(teamId: Long) {
    viewModelScope.launch {
      repository.setActiveTeam(teamId)
      notify("Equipo activo actualizado")
    }
  }

  fun deleteTeam(teamId: Long) {
    viewModelScope.launch {
      repository.deleteTeam(teamId)
      notify("Equipo eliminado")
    }
  }

  // --- Player Management ---
  fun savePlayer(player: PlayerEntity) {
    viewModelScope.launch {
      repository.savePlayer(player)
      notify("Jugador #${player.jerseyNumber} guardado")
    }
  }

  fun deletePlayer(playerId: Long) {
    viewModelScope.launch {
      repository.deletePlayer(playerId)
      notify("Jugador eliminado")
    }
  }

  // --- Court & Lineups Controller ---
  fun assignPlayerToZone(zone: CourtZone, playerId: Long?) {
    _courtState.value = CourtPositionsController.assignPlayerToZone(_courtState.value, zone, playerId)
  }

  fun swapCourtZones(a: CourtZone, b: CourtZone) {
    _courtState.value = CourtPositionsController.swapZones(_courtState.value, a, b)
  }

  fun rotateCourtClockwise() {
    when (val res = CourtPositionsController.rotateClockwise(_courtState.value)) {
      is CourtActionResult.Success -> {
        _courtState.value = res.state
        res.infoMessage?.let { notify(it) }
      }
      is CourtActionResult.ValidationError -> notify(res.reason)
    }
  }

  fun rotateCourtCounterClockwise() {
    when (val res = CourtPositionsController.rotateCounterClockwise(_courtState.value)) {
      is CourtActionResult.Success -> {
        _courtState.value = res.state
        res.infoMessage?.let { notify(it) }
      }
      is CourtActionResult.ValidationError -> notify(res.reason)
    }
  }

  fun setCourtSetter(playerId: Long?) {
    _courtState.value = _courtState.value.copy(setterId = playerId)
  }

  fun setCourtCaptain(playerId: Long?) {
    _courtState.value = _courtState.value.copy(captainId = playerId)
  }

  fun enterLiberoOnCourt(liberoId: Long, zone: CourtZone) {
    when (val res = CourtPositionsController.enterLibero(_courtState.value, liberoId, zone)) {
      is CourtActionResult.Success -> {
        _courtState.value = res.state
        res.infoMessage?.let { notify(it) }
      }
      is CourtActionResult.ValidationError -> notify(res.reason)
    }
  }

  fun exitLiberoFromCourt(liberoId: Long) {
    when (val res = CourtPositionsController.exitLibero(_courtState.value, liberoId)) {
      is CourtActionResult.Success -> {
        _courtState.value = res.state
        res.infoMessage?.let { notify(it) }
      }
      is CourtActionResult.ValidationError -> notify(res.reason)
    }
  }

  fun substituteOnCourt(zone: CourtZone, playerInId: Long) {
    when (val res = CourtPositionsController.substitutePlayer(_courtState.value, zone, playerInId)) {
      is CourtActionResult.Success -> {
        _courtState.value = res.state
        res.infoMessage?.let { notify(it) }
      }
      is CourtActionResult.ValidationError -> notify(res.reason)
    }
  }

  fun applyTacticalFormation(formation: FormationType) {
    val system = when (formation) {
      FormationType.SISTEMA_4_2 -> TacticalSystem.SYSTEM_4_2
      FormationType.SISTEMA_6_2 -> TacticalSystem.SYSTEM_6_2
      else -> TacticalSystem.SYSTEM_5_1
    }
    _courtState.value = _courtState.value.copy(
      activeFormation = formation,
      tacticalSystem = system,
      tacticalPositions = CourtPositionsController.defaultTacticalPreset(formation),
    )
  }

  fun updateTacticalZonePoint(zone: CourtZone, point: NormalizedPoint) {
    val updated = _courtState.value.tacticalPositions.toMutableMap()
    updated[zone] = NormalizedPoint(point.x.coerceIn(0.08f, 0.92f), point.y.coerceIn(0.08f, 0.92f))
    _courtState.value = _courtState.value.copy(tacticalPositions = updated)
  }

  fun saveFormation(name: String, isStartingLineup: Boolean, existingId: Long = 0L) {
    val team = activeTeam.value ?: return
    viewModelScope.launch {
      val state = _courtState.value
      val json = VolleyPulseRepository.encodeCourtState(state)
      if (isStartingLineup) {
        activeFormations.value.filter { it.isStartingLineup && it.id != existingId }.forEach { old ->
          repository.saveFormation(old.copy(isStartingLineup = false))
        }
      }
      repository.saveFormation(
        FormationEntity(
          id = existingId,
          teamId = team.id,
          name = name,
          formationType = state.activeFormation.name,
          tacticalSystem = state.tacticalSystem.name,
          rotationNumber = state.rotation.code,
          positionsJson = json,
          isStartingLineup = isStartingLineup,
          updatedAt = System.currentTimeMillis(),
        )
      )
      notify(if (isStartingLineup) "Alineación inicial guardada" else "Formación '$name' guardada")
    }
  }

  fun loadFormation(formation: FormationEntity) {
    _courtState.value = VolleyPulseRepository.decodeCourtState(formation.positionsJson)
    notify("Formación '${formation.name}' cargada")
  }

  fun deleteFormation(id: Long) {
    viewModelScope.launch {
      repository.deleteFormation(id)
      notify("Formación eliminada")
    }
  }

  // --- Match Creation ---
  fun createMatch(
    opponentName: String,
    tournament: String,
    setsToWin: Int,
    pointsPerSet: Int,
    decidingSetPoints: Int,
    maxSubsPerSet: Int,
    maxLiberos: Int,
    useCurrentLineup: Boolean,
    startImmediately: Boolean,
    onCreated: (Long) -> Unit,
  ) {
    val team = activeTeam.value ?: return
    viewModelScope.launch {
      val initialCourt = if (useCurrentLineup) {
        _courtState.value.copy(subsUsedThisSet = 0, maxSubsPerSet = maxSubsPerSet, maxLiberos = maxLiberos)
      } else {
        CourtState(maxSubsPerSet = maxSubsPerSet, maxLiberos = maxLiberos)
      }
      val now = System.currentTimeMillis()
      val matchId = repository.createMatch(
        MatchEntity(
          teamId = team.id,
          opponentName = opponentName.trim(),
          tournament = tournament.trim().ifBlank { "Liga" },
          status = if (startImmediately) MatchStatus.EN_VIVO.name else MatchStatus.PROGRAMADO.name,
          setsToWin = setsToWin,
          pointsPerSet = pointsPerSet,
          decidingSetPoints = decidingSetPoints,
          maxSubsPerSet = maxSubsPerSet,
          maxLiberos = maxLiberos,
          lineupJson = VolleyPulseRepository.encodeCourtState(initialCourt),
          currentRotation = initialCourt.rotation.code,
          isOurServe = initialCourt.isOurServe,
          scheduledAt = now,
          startedAt = if (startImmediately) now else null,
        )
      )
      notify("Partido vs $opponentName creado")
      onCreated(matchId)
    }
  }

  fun deleteMatch(matchId: Long) {
    viewModelScope.launch {
      repository.deleteMatch(matchId)
      notify("Partido eliminado")
    }
  }

  // --- Scouting ---
  fun saveScoutingReport(report: ScoutingReportEntity) {
    viewModelScope.launch {
      repository.saveScoutingReport(report.copy(updatedAt = System.currentTimeMillis()))
      notify("Scouting de ${report.opponentName} guardado")
    }
  }

  fun deleteScoutingReport(id: Long) {
    viewModelScope.launch {
      repository.deleteScoutingReport(id)
      notify("Reporte de scouting eliminado")
    }
  }

  // --- Tactical Board ---
  fun saveTacticalPlay(play: TacticalPlayEntity) {
    viewModelScope.launch {
      repository.saveTacticalPlay(play.copy(updatedAt = System.currentTimeMillis()))
      notify("Jugada '${play.title}' guardada")
    }
  }

  fun duplicateTacticalPlay(play: TacticalPlayEntity) {
    viewModelScope.launch {
      repository.saveTacticalPlay(
        play.copy(
          id = 0L,
          title = "${play.title} (Copia)",
          updatedAt = System.currentTimeMillis(),
        )
      )
      notify("Jugada duplicada")
    }
  }

  fun deleteTacticalPlay(id: Long) {
    viewModelScope.launch {
      repository.deleteTacticalPlay(id)
      notify("Jugada eliminada")
    }
  }

  // --- Trainings & Drills ---
  fun saveTrainingSession(session: TrainingSessionEntity, onSaved: (Long) -> Unit = {}) {
    viewModelScope.launch {
      val id = repository.saveTrainingSession(session)
      notify("Entrenamiento '${session.title}' guardado")
      onSaved(id)
    }
  }

  fun deleteTrainingSession(id: Long) {
    viewModelScope.launch {
      repository.deleteTrainingSession(id)
      notify("Entrenamiento eliminado")
    }
  }

  fun saveDrill(drill: TrainingDrillEntity) {
    viewModelScope.launch {
      repository.saveDrill(drill)
      notify("Ejercicio '${drill.name}' guardado")
    }
  }

  fun deleteDrill(id: Long) {
    viewModelScope.launch {
      repository.deleteDrill(id)
      notify("Ejercicio eliminado")
    }
  }

  // --- Profile & Settings ---
  fun updateCoachProfile(
    name: String,
    role: String,
    email: String,
    phone: String,
    bio: String,
    photoUri: String?,
  ) {
    viewModelScope.launch {
      prefsRepo.updateCoachProfile(name, role, email, phone, bio, photoUri)
      notify("Perfil actualizado")
    }
  }

  fun updateSettings(
    isDarkTheme: Boolean,
    notificationsEnabled: Boolean,
    defaultSetsToWin: Int,
    defaultPointsPerSet: Int,
    defaultDecidingSetPoints: Int,
    defaultMaxSubsPerSet: Int,
    defaultMaxLiberos: Int,
    useMetricUnits: Boolean,
    statsDecimals: Int,
    showZoneLabelsOnCourt: Boolean,
  ) {
    viewModelScope.launch {
      prefsRepo.updateSettings(
        isDarkTheme,
        notificationsEnabled,
        defaultSetsToWin,
        defaultPointsPerSet,
        defaultDecidingSetPoints,
        defaultMaxSubsPerSet,
        defaultMaxLiberos,
        useMetricUnits,
        statsDecimals,
        showZoneLabelsOnCourt,
      )
      notify("Configuración guardada")
    }
  }

  // --- Export & Backup ---
  fun exportReportPdf(doc: ReportDocumentData, fileName: String) {
    viewModelScope.launch {
      val ctx = getApplication<Application>()
      val file = ExportManager.exportPdf(ctx, fileName, doc)
      ExportManager.shareFile(ctx, file, "application/pdf", "Compartir Reporte PDF")
    }
  }

  fun exportReportCsv(doc: ReportDocumentData, fileName: String) {
    viewModelScope.launch {
      val ctx = getApplication<Application>()
      val file = ExportManager.exportCsv(ctx, fileName, doc)
      ExportManager.shareFile(ctx, file, "text/csv", "Compartir Reporte CSV")
    }
  }

  fun exportReportJson(fileName: String, jsonText: String) {
    viewModelScope.launch {
      val ctx = getApplication<Application>()
      val file = ExportManager.exportJson(ctx, fileName, jsonText)
      ExportManager.shareFile(ctx, file, "application/json", "Compartir Reporte JSON")
    }
  }

  fun exportHeatmapPng(title: String, events: List<MatchEventEntity>) {
    viewModelScope.launch {
      val ctx = getApplication<Application>()
      val file = ExportManager.exportHeatmapPng(
        ctx,
        "heatmap_${System.currentTimeMillis()}",
        title,
        events,
      )
      ExportManager.shareFile(ctx, file, "image/png", "Compartir Mapa de Calor PNG")
    }
  }

  fun exportFullBackup() {
    viewModelScope.launch {
      val ctx = getApplication<Application>()
      val json = BackupManager.createFullBackupJson(repository.getDao())
      val file = ExportManager.exportJson(ctx, "volleypulse_backup_${System.currentTimeMillis()}", json)
      ExportManager.shareFile(ctx, file, "application/json", "Exportar Copia de Seguridad")
    }
  }

  fun restoreFullBackup(uri: Uri) {
    viewModelScope.launch {
      val ctx = getApplication<Application>()
      val result = BackupManager.restoreFromUri(ctx, uri, repository.getDao())
      result.onSuccess { count ->
        notify("Respaldo restaurado ($count equipos)")
      }.onFailure { err ->
        notify("Error al restaurar: ${err.message ?: "archivo inválido"}")
      }
    }
  }
}
