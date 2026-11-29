package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.AppDatabase
import com.example.data.local.LiberoReplacementEntity
import com.example.data.local.MatchEntity
import com.example.data.local.MatchEventEntity
import com.example.data.local.MatchSetEntity
import com.example.data.local.PlayerEntity
import com.example.data.local.SubstitutionEntity
import com.example.data.repository.VolleyPulseRepository
import com.example.domain.logic.CourtActionResult
import com.example.domain.logic.CourtPositionsController
import com.example.domain.logic.CourtState
import com.example.domain.model.ActionOutcome
import com.example.domain.model.CourtZone
import com.example.domain.model.MatchStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class LiveMatchUiState(
  val match: MatchEntity? = null,
  val sets: List<MatchSetEntity> = emptyList(),
  val currentSet: MatchSetEntity? = null,
  val events: List<MatchEventEntity> = emptyList(),
  val players: List<PlayerEntity> = emptyList(),
  val substitutions: List<SubstitutionEntity> = emptyList(),
  val liberoReplacements: List<LiberoReplacementEntity> = emptyList(),
  val courtState: CourtState = CourtState(),
  val elapsedSeconds: Long = 0L,
  val isTimerRunning: Boolean = false,
)

class LiveMatchViewModel(
  application: Application,
  private val matchId: Long,
) : AndroidViewModel(application) {

  private val dao = AppDatabase.getInstance(application).volleyPulseDao()
  private val repository = VolleyPulseRepository(dao)

  private val _uiMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
  val uiMessage = _uiMessage.asSharedFlow()

  private val _elapsedSeconds = MutableStateFlow(0L)
  private val _isTimerRunning = MutableStateFlow(false)
  private var timerJob: Job? = null
  private var lastEventTimestampMs: Long = 0L

  val uiState: StateFlow<LiveMatchUiState> = combine(
    repository.observeMatch(matchId),
    repository.setsForMatch(matchId),
    repository.eventsForMatch(matchId),
    repository.allPlayers,
    repository.subsForMatch(matchId),
    repository.liberosForMatch(matchId),
    _elapsedSeconds,
    _isTimerRunning,
  ) { values ->
    @Suppress("UNCHECKED_CAST")
    val match = values[0] as MatchEntity?
    @Suppress("UNCHECKED_CAST")
    val sets = values[1] as List<MatchSetEntity>
    @Suppress("UNCHECKED_CAST")
    val events = values[2] as List<MatchEventEntity>
    @Suppress("UNCHECKED_CAST")
    val allPlayers = values[3] as List<PlayerEntity>
    @Suppress("UNCHECKED_CAST")
    val subs = values[4] as List<SubstitutionEntity>
    @Suppress("UNCHECKED_CAST")
    val liberos = values[5] as List<LiberoReplacementEntity>
    val elapsed = values[6] as Long
    val running = values[7] as Boolean

    val teamPlayers = if (match != null) allPlayers.filter { it.teamId == match.teamId } else emptyList()
    val currentSet = match?.let { m -> sets.firstOrNull { it.setNumber == m.currentSetNumber } } ?: sets.lastOrNull()
    val courtState = VolleyPulseRepository.decodeCourtState(match?.lineupJson)
      .copy(
        subsUsedThisSet = currentSet?.subsUsed ?: 0,
        maxSubsPerSet = match?.maxSubsPerSet ?: 6,
        maxLiberos = match?.maxLiberos ?: 1,
        isOurServe = match?.isOurServe ?: true,
      )
    LiveMatchUiState(
      match = match,
      sets = sets,
      currentSet = currentSet,
      events = events,
      players = teamPlayers,
      substitutions = subs,
      liberoReplacements = liberos,
      courtState = courtState,
      elapsedSeconds = if (running) elapsed else (match?.durationSeconds ?: elapsed),
      isTimerRunning = running,
    )
  }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LiveMatchUiState())

  init {
    viewModelScope.launch {
      val initialMatch = repository.getMatchOnce(matchId)
      if (initialMatch != null) {
        _elapsedSeconds.value = initialMatch.durationSeconds
        if (initialMatch.status == MatchStatus.EN_VIVO.name) {
          startMatchOrResume()
        }
      }
    }
  }

  private fun notify(msg: String) {
    _uiMessage.tryEmit(msg)
  }

  fun startMatchOrResume() {
    val match = uiState.value.match ?: return
    if (match.status == MatchStatus.FINALIZADO.name) return
    viewModelScope.launch {
      if (match.status == MatchStatus.PROGRAMADO.name) {
        repository.updateMatch(
          match.copy(
            status = MatchStatus.EN_VIVO.name,
            startedAt = match.startedAt ?: System.currentTimeMillis(),
          )
        )
      }
      if (!_isTimerRunning.value) {
        _isTimerRunning.value = true
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
          while (_isTimerRunning.value) {
            delay(1000L)
            _elapsedSeconds.value += 1L
            if (_elapsedSeconds.value % 5L == 0L) {
              uiState.value.match?.let { cur ->
                repository.updateMatch(cur.copy(durationSeconds = _elapsedSeconds.value))
              }
            }
          }
        }
      }
    }
  }

  fun pauseTimer() {
    _isTimerRunning.value = false
    timerJob?.cancel()
    viewModelScope.launch {
      uiState.value.match?.let { cur ->
        repository.updateMatch(cur.copy(durationSeconds = _elapsedSeconds.value))
      }
    }
  }

  /**
   * Records a match action with duplicate-tap protection (400ms debounce),
   * automatic score updates, and FIVB side-out clockwise rotation when regaining serve.
   */
  fun recordAction(
    playerId: Long?,
    zone: CourtZone,
    outcome: ActionOutcome,
    coordX: Float? = null,
    coordY: Float? = null,
    note: String = "",
  ) {
    val now = System.currentTimeMillis()
    if (now - lastEventTimestampMs < 400L) return // Accidental double-tap protection
    lastEventTimestampMs = now

    val state = uiState.value
    val match = state.match ?: return
    val currentSet = state.currentSet ?: return
    if (match.status == MatchStatus.FINALIZADO.name) {
      notify("El partido ya finalizó.")
      return
    }
    if (match.status == MatchStatus.PROGRAMADO.name) {
      startMatchOrResume()
    }

    viewModelScope.launch {
      val wasOurServe = match.isOurServe
      val nextOurScore = currentSet.ourScore + if (outcome.isOurPoint) 1 else 0
      val nextOppScore = currentSet.opponentScore + if (outcome.isOpponentPoint) 1 else 0

      var updatedCourt = state.courtState
      var nextIsOurServe = wasOurServe
      var rotationMessage: String? = null

      if (outcome.isOurPoint) {
        if (!wasOurServe) {
          // Side-out won -> regain serve -> rotate clockwise!
          when (val rotRes = CourtPositionsController.rotateClockwise(updatedCourt)) {
            is CourtActionResult.Success -> {
              updatedCourt = rotRes.state.copy(isOurServe = true)
              rotationMessage = rotRes.infoMessage
            }
            is CourtActionResult.ValidationError -> Unit
          }
        }
        nextIsOurServe = true
      } else if (outcome.isOpponentPoint) {
        nextIsOurServe = false
        updatedCourt = updatedCourt.copy(isOurServe = false)
      }

      repository.insertMatchEvent(
        MatchEventEntity(
          matchId = match.id,
          setNumber = currentSet.setNumber,
          teamId = match.teamId,
          playerId = playerId,
          rotationNumber = updatedCourt.rotation.code,
          zone = zone.code,
          actionCategory = outcome.category.name,
          actionOutcome = outcome.name,
          coordX = coordX,
          coordY = coordY,
          ourScoreAfter = nextOurScore,
          opponentScoreAfter = nextOppScore,
          isOurServeBefore = wasOurServe,
          matchElapsedSeconds = _elapsedSeconds.value,
          timestamp = now,
          note = note,
        )
      )

      repository.updateMatchSet(
        currentSet.copy(
          ourScore = nextOurScore,
          opponentScore = nextOppScore,
        )
      )

      repository.updateMatch(
        match.copy(
          status = MatchStatus.EN_VIVO.name,
          isOurServe = nextIsOurServe,
          currentRotation = updatedCourt.rotation.code,
          lineupJson = VolleyPulseRepository.encodeCourtState(updatedCourt),
          durationSeconds = _elapsedSeconds.value,
        )
      )

      rotationMessage?.let { notify(it) }
    }
  }

  fun adjustScoreManually(ourDelta: Int, oppDelta: Int) {
    val state = uiState.value
    val match = state.match ?: return
    val currentSet = state.currentSet ?: return
    viewModelScope.launch {
      val newOur = (currentSet.ourScore + ourDelta).coerceAtLeast(0)
      val newOpp = (currentSet.opponentScore + oppDelta).coerceAtLeast(0)
      repository.updateMatchSet(currentSet.copy(ourScore = newOur, opponentScore = newOpp))
      if (ourDelta > 0 && !match.isOurServe) {
        when (val rotRes = CourtPositionsController.rotateClockwise(state.courtState)) {
          is CourtActionResult.Success -> {
            val nextCourt = rotRes.state.copy(isOurServe = true)
            repository.updateMatch(
              match.copy(
                isOurServe = true,
                currentRotation = nextCourt.rotation.code,
                lineupJson = VolleyPulseRepository.encodeCourtState(nextCourt),
              )
            )
          }
          is CourtActionResult.ValidationError -> Unit
        }
      } else if (oppDelta > 0) {
        repository.updateMatch(match.copy(isOurServe = false))
      }
    }
  }

  fun undoLastEvent() {
    val state = uiState.value
    val match = state.match ?: return
    val currentSet = state.currentSet ?: return
    val lastEvent = state.events.firstOrNull { it.setNumber == currentSet.setNumber } ?: return
    val outcome = runCatching { ActionOutcome.valueOf(lastEvent.actionOutcome) }.getOrNull()

    viewModelScope.launch {
      repository.deleteMatchEvent(lastEvent)
      val revertedOur = (currentSet.ourScore - if (outcome?.isOurPoint == true) 1 else 0).coerceAtLeast(0)
      val revertedOpp = (currentSet.opponentScore - if (outcome?.isOpponentPoint == true) 1 else 0).coerceAtLeast(0)
      repository.updateMatchSet(currentSet.copy(ourScore = revertedOur, opponentScore = revertedOpp))

      var revertedCourt = state.courtState
      // If this event caused a side-out rotation (we gained serve from opponent), rotate back
      if (outcome?.isOurPoint == true && !lastEvent.isOurServeBefore) {
        when (val res = CourtPositionsController.rotateCounterClockwise(revertedCourt)) {
          is CourtActionResult.Success -> revertedCourt = res.state
          is CourtActionResult.ValidationError -> Unit
        }
      }
      revertedCourt = revertedCourt.copy(isOurServe = lastEvent.isOurServeBefore)

      repository.updateMatch(
        match.copy(
          isOurServe = lastEvent.isOurServeBefore,
          currentRotation = revertedCourt.rotation.code,
          lineupJson = VolleyPulseRepository.encodeCourtState(revertedCourt),
        )
      )
      notify("Último evento deshecho")
    }
  }

  fun updateEvent(event: MatchEventEntity, newOutcome: ActionOutcome, newPlayerId: Long?, newZone: CourtZone) {
    val state = uiState.value
    val oldOutcome = runCatching { ActionOutcome.valueOf(event.actionOutcome) }.getOrNull()
    val targetSet = state.sets.firstOrNull { it.setNumber == event.setNumber } ?: return

    viewModelScope.launch {
      val ourDelta = (if (newOutcome.isOurPoint) 1 else 0) - (if (oldOutcome?.isOurPoint == true) 1 else 0)
      val oppDelta = (if (newOutcome.isOpponentPoint) 1 else 0) - (if (oldOutcome?.isOpponentPoint == true) 1 else 0)

      repository.updateMatchEvent(
        event.copy(
          playerId = newPlayerId,
          zone = newZone.code,
          actionCategory = newOutcome.category.name,
          actionOutcome = newOutcome.name,
          ourScoreAfter = (event.ourScoreAfter + ourDelta).coerceAtLeast(0),
          opponentScoreAfter = (event.opponentScoreAfter + oppDelta).coerceAtLeast(0),
        )
      )
      repository.updateMatchSet(
        targetSet.copy(
          ourScore = (targetSet.ourScore + ourDelta).coerceAtLeast(0),
          opponentScore = (targetSet.opponentScore + oppDelta).coerceAtLeast(0),
        )
      )
      notify("Evento actualizado")
    }
  }

  fun deleteEvent(event: MatchEventEntity) {
    val state = uiState.value
    val outcome = runCatching { ActionOutcome.valueOf(event.actionOutcome) }.getOrNull()
    val targetSet = state.sets.firstOrNull { it.setNumber == event.setNumber } ?: return
    viewModelScope.launch {
      repository.deleteMatchEvent(event)
      repository.updateMatchSet(
        targetSet.copy(
          ourScore = (targetSet.ourScore - if (outcome?.isOurPoint == true) 1 else 0).coerceAtLeast(0),
          opponentScore = (targetSet.opponentScore - if (outcome?.isOpponentPoint == true) 1 else 0).coerceAtLeast(0),
        )
      )
      notify("Evento eliminado y marcador actualizado")
    }
  }

  fun rotateManual(clockwise: Boolean) {
    val state = uiState.value
    val match = state.match ?: return
    val result = if (clockwise) {
      CourtPositionsController.rotateClockwise(state.courtState)
    } else {
      CourtPositionsController.rotateCounterClockwise(state.courtState)
    }
    when (result) {
      is CourtActionResult.Success -> {
        viewModelScope.launch {
          repository.updateMatch(
            match.copy(
              currentRotation = result.state.rotation.code,
              lineupJson = VolleyPulseRepository.encodeCourtState(result.state),
            )
          )
          result.infoMessage?.let { notify(it) }
        }
      }
      is CourtActionResult.ValidationError -> notify(result.reason)
    }
  }

  fun toggleServePossession() {
    val state = uiState.value
    val match = state.match ?: return
    viewModelScope.launch {
      val nextServe = !match.isOurServe
      val nextCourt = state.courtState.copy(isOurServe = nextServe)
      repository.updateMatch(
        match.copy(
          isOurServe = nextServe,
          lineupJson = VolleyPulseRepository.encodeCourtState(nextCourt),
        )
      )
    }
  }

  fun assignZoneInMatch(zone: CourtZone, playerId: Long?) {
    val state = uiState.value
    val match = state.match ?: return
    val nextCourt = CourtPositionsController.assignPlayerToZone(state.courtState, zone, playerId)
    viewModelScope.launch {
      repository.updateMatch(match.copy(lineupJson = VolleyPulseRepository.encodeCourtState(nextCourt)))
    }
  }

  fun performSubstitution(zone: CourtZone, playerInId: Long) {
    val state = uiState.value
    val match = state.match ?: return
    val currentSet = state.currentSet ?: return
    val playerOutId = state.courtState.zoneAssignments[zone]
    when (val res = CourtPositionsController.substitutePlayer(state.courtState, zone, playerInId)) {
      is CourtActionResult.Success -> {
        viewModelScope.launch {
          if (playerOutId != null) {
            repository.insertSubstitution(
              SubstitutionEntity(
                matchId = match.id,
                setNumber = currentSet.setNumber,
                playerOutId = playerOutId,
                playerInId = playerInId,
                zone = zone.code,
                ourScore = currentSet.ourScore,
                opponentScore = currentSet.opponentScore,
                matchElapsedSeconds = _elapsedSeconds.value,
              )
            )
          }
          repository.updateMatchSet(currentSet.copy(subsUsed = res.state.subsUsedThisSet))
          repository.updateMatch(match.copy(lineupJson = VolleyPulseRepository.encodeCourtState(res.state)))
          notify("Sustitución registrada (${res.state.subsUsedThisSet}/${match.maxSubsPerSet})")
        }
      }
      is CourtActionResult.ValidationError -> notify(res.reason)
    }
  }

  fun enterLiberoInMatch(liberoId: Long, zone: CourtZone) {
    val state = uiState.value
    val match = state.match ?: return
    val currentSet = state.currentSet ?: return
    when (val res = CourtPositionsController.enterLibero(state.courtState, liberoId, zone)) {
      is CourtActionResult.Success -> {
        viewModelScope.launch {
          val replacedId = res.state.replacedPlayerForLibero(liberoId) ?: return@launch
          repository.insertLiberoReplacement(
            LiberoReplacementEntity(
              matchId = match.id,
              setNumber = currentSet.setNumber,
              liberoId = liberoId,
              replacedPlayerId = replacedId,
              zone = zone.code,
              isEntry = true,
              ourScore = currentSet.ourScore,
              opponentScore = currentSet.opponentScore,
            )
          )
          repository.updateMatch(match.copy(lineupJson = VolleyPulseRepository.encodeCourtState(res.state)))
          notify("Entrada de líbero en ${zone.code}")
        }
      }
      is CourtActionResult.ValidationError -> notify(res.reason)
    }
  }

  fun exitLiberoInMatch(liberoId: Long) {
    val state = uiState.value
    val match = state.match ?: return
    val currentSet = state.currentSet ?: return
    val link = state.courtState.activeLiberos.firstOrNull { it.liberoId == liberoId }
    when (val res = CourtPositionsController.exitLibero(state.courtState, liberoId)) {
      is CourtActionResult.Success -> {
        viewModelScope.launch {
          if (link != null) {
            repository.insertLiberoReplacement(
              LiberoReplacementEntity(
                matchId = match.id,
                setNumber = currentSet.setNumber,
                liberoId = liberoId,
                replacedPlayerId = link.replacedPlayerId,
                zone = link.zone.code,
                isEntry = false,
                ourScore = currentSet.ourScore,
                opponentScore = currentSet.opponentScore,
              )
            )
          }
          repository.updateMatch(match.copy(lineupJson = VolleyPulseRepository.encodeCourtState(res.state)))
          notify("Salida de líbero")
        }
      }
      is CourtActionResult.ValidationError -> notify(res.reason)
    }
  }

  fun callTimeout(isOurTimeout: Boolean) {
    val state = uiState.value
    val currentSet = state.currentSet ?: return
    viewModelScope.launch {
      if (isOurTimeout) {
        if (currentSet.ourTimeouts >= 2) {
          notify("Máximo 2 tiempos fuera por set alcanzado.")
          return@launch
        }
        repository.updateMatchSet(currentSet.copy(ourTimeouts = currentSet.ourTimeouts + 1))
        notify("Tiempo fuera solicitado (${currentSet.ourTimeouts + 1}/2)")
      } else {
        if (currentSet.opponentTimeouts >= 2) {
          notify("El rival ya usó sus 2 tiempos fuera en este set.")
          return@launch
        }
        repository.updateMatchSet(currentSet.copy(opponentTimeouts = currentSet.opponentTimeouts + 1))
        notify("Tiempo fuera del rival registrado")
      }
    }
  }

  fun advanceToNextSet() {
    val state = uiState.value
    val match = state.match ?: return
    val currentSet = state.currentSet ?: return
    viewModelScope.launch {
      if (currentSet.ourScore == currentSet.opponentScore) {
        notify("El set no puede cerrarse empatado.")
        return@launch
      }
      val weWonSet = currentSet.ourScore > currentSet.opponentScore
      val newOurSets = match.ourSetsWon + if (weWonSet) 1 else 0
      val newOppSets = match.opponentSetsWon + if (!weWonSet) 1 else 0

      repository.updateMatchSet(
        currentSet.copy(isFinished = true, finishedAt = System.currentTimeMillis())
      )

      if (newOurSets >= match.setsToWin || newOppSets >= match.setsToWin) {
        _isTimerRunning.value = false
        timerJob?.cancel()
        repository.updateMatch(
          match.copy(
            ourSetsWon = newOurSets,
            opponentSetsWon = newOppSets,
            status = MatchStatus.FINALIZADO.name,
            finishedAt = System.currentTimeMillis(),
            durationSeconds = _elapsedSeconds.value,
          )
        )
        notify("Partido finalizado ($newOurSets - $newOppSets)")
      } else {
        val nextSetNum = currentSet.setNumber + 1
        repository.insertMatchSet(MatchSetEntity(matchId = match.id, setNumber = nextSetNum))
        val resetCourt = state.courtState.copy(subsUsedThisSet = 0)
        repository.updateMatch(
          match.copy(
            ourSetsWon = newOurSets,
            opponentSetsWon = newOppSets,
            currentSetNumber = nextSetNum,
            lineupJson = VolleyPulseRepository.encodeCourtState(resetCourt),
            durationSeconds = _elapsedSeconds.value,
          )
        )
        notify("Iniciando Set $nextSetNum")
      }
    }
  }

  fun finishMatchNow() {
    val state = uiState.value
    val match = state.match ?: return
    val currentSet = state.currentSet
    viewModelScope.launch {
      _isTimerRunning.value = false
      timerJob?.cancel()
      var ourSets = match.ourSetsWon
      var oppSets = match.opponentSetsWon
      if (currentSet != null && !currentSet.isFinished && (currentSet.ourScore > 0 || currentSet.opponentScore > 0)) {
        repository.updateMatchSet(currentSet.copy(isFinished = true, finishedAt = System.currentTimeMillis()))
        if (currentSet.ourScore > currentSet.opponentScore) ourSets++
        else if (currentSet.opponentScore > currentSet.ourScore) oppSets++
      }
      repository.updateMatch(
        match.copy(
          ourSetsWon = ourSets,
          opponentSetsWon = oppSets,
          status = MatchStatus.FINALIZADO.name,
          finishedAt = System.currentTimeMillis(),
          durationSeconds = _elapsedSeconds.value,
        )
      )
      notify("Partido finalizado y guardado")
    }
  }

  override fun onCleared() {
    timerJob?.cancel()
    super.onCleared()
  }
}
