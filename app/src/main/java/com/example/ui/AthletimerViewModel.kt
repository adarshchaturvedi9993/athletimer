package com.example.ui

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.TickSoundPlayer
import com.example.data.local.InterruptedSessionSnapshot
import com.example.data.local.PreferencesRepository
import com.example.data.repository.HistoryRepository
import com.example.domain.model.AppSettings
import com.example.domain.model.SprintDistance
import com.example.domain.model.StopwatchSession
import com.example.domain.model.StopwatchStatus
import com.example.domain.model.ThemeMode
import com.example.domain.model.TickVolume
import com.example.engine.StopwatchEngine
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class HistoryFilter(val label: String, val distance: SprintDistance?) {
    ALL("ALL", null),
    D100M("100M", SprintDistance.D100M),
    D200M("200M", SprintDistance.D200M),
    D400M("400M", SprintDistance.D400M)
}

enum class VolumeBannerType {
    STARTED,
    PAUSED,
    RESUMED,
    STOPPED
}

data class VolumeBannerMessage(
    val id: Long,
    val type: VolumeBannerType
)

data class StopwatchUiState(
    val status: StopwatchStatus = StopwatchStatus.READY,
    val selectedDistance: SprintDistance = SprintDistance.D100M,
    val elapsedMs: Long = 0L,
    val lastCompletedIsPersonalBest: Boolean = false,
    val volumeBanner: VolumeBannerMessage? = null,
    val pendingStopConfirmation: Boolean = false,
    val pendingDiscardConfirmation: Boolean = false,
    val interruptedSession: InterruptedSessionSnapshot? = null
)

sealed interface UiFeedbackEvent {
    data object HapticTap : UiFeedbackEvent
    data object HapticStrong : UiFeedbackEvent
    data class ShowMessage(val message: String) : UiFeedbackEvent
}

class AthletimerViewModel(
    private val engine: StopwatchEngine,
    private val historyRepository: HistoryRepository,
    private val preferencesRepository: PreferencesRepository,
    private val tickSoundPlayer: TickSoundPlayer
) : ViewModel() {

    private val _isAppReady = MutableStateFlow(false)
    val isAppReady: StateFlow<Boolean> = _isAppReady.asStateFlow()

    private val _stopwatchState = MutableStateFlow(StopwatchUiState())
    val stopwatchState: StateFlow<StopwatchUiState> = _stopwatchState.asStateFlow()

    private val _historyFilter = MutableStateFlow(HistoryFilter.ALL)
    val historyFilter: StateFlow<HistoryFilter> = _historyFilter.asStateFlow()

    private val _feedbackEvents = MutableSharedFlow<UiFeedbackEvent>(extraBufferCapacity = 8)
    val feedbackEvents: SharedFlow<UiFeedbackEvent> = _feedbackEvents.asSharedFlow()

    val settings: StateFlow<AppSettings> = preferencesRepository.settingsFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = AppSettings()
        )

    val personalBest100m: StateFlow<StopwatchSession?> =
        historyRepository.getPersonalBest(SprintDistance.D100M)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val personalBest200m: StateFlow<StopwatchSession?> =
        historyRepository.getPersonalBest(SprintDistance.D200M)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val personalBest400m: StateFlow<StopwatchSession?> =
        historyRepository.getPersonalBest(SprintDistance.D400M)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val totalSessionCount: StateFlow<Int> =
        historyRepository.totalSessionCount
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val allSessions: StateFlow<List<StopwatchSession>> =
        historyRepository.allSessions
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredSessions: StateFlow<List<StopwatchSession>> =
        combine(allSessions, _historyFilter) { sessions, filter ->
            val target = filter.distance
            if (target == null) sessions else sessions.filter { it.distance == target }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private var timerLoopJob: Job? = null
    private var tickLoopJob: Job? = null
    private var bannerJob: Job? = null
    private var lastVolumeUpAtMs: Long = 0L
    private var lastVolumeDownAtMs: Long = 0L

    init {
        viewModelScope.launch {
            val initialSettings = preferencesRepository.getInitialSettings()
            engine.selectDistance(initialSettings.defaultDistance)
            val interrupted = preferencesRepository.readInterruptedSession(SystemClock.elapsedRealtime())
            _stopwatchState.update {
                it.copy(
                    selectedDistance = initialSettings.defaultDistance,
                    interruptedSession = interrupted
                )
            }
            _isAppReady.value = true
        }
    }

    fun selectDistance(distance: SprintDistance, lockedMessage: String) {
        val snap = engine.snapshot()
        if (snap.status == StopwatchStatus.RUNNING || snap.status == StopwatchStatus.PAUSED) {
            _feedbackEvents.tryEmit(UiFeedbackEvent.ShowMessage(lockedMessage))
            return
        }
        if (snap.status == StopwatchStatus.COMPLETED) {
            engine.reset()
        }
        if (engine.selectDistance(distance)) {
            emitHaptic(strong = false)
            _stopwatchState.update {
                it.copy(
                    status = StopwatchStatus.READY,
                    selectedDistance = distance,
                    elapsedMs = 0L,
                    lastCompletedIsPersonalBest = false
                )
            }
        }
    }

    fun onStartOrResumeClicked() {
        val status = engine.snapshot().status
        when (status) {
            StopwatchStatus.READY -> startSession(fromVolume = false)
            StopwatchStatus.PAUSED -> resumeSession(fromVolume = false)
            StopwatchStatus.RUNNING, StopwatchStatus.COMPLETED -> Unit
        }
    }

    fun onPauseClicked() {
        if (engine.snapshot().status == StopwatchStatus.RUNNING) {
            pauseSession(fromVolume = false)
        }
    }

    fun onStopClicked() {
        val status = engine.snapshot().status
        if (status != StopwatchStatus.RUNNING && status != StopwatchStatus.PAUSED) return
        requestStop(fromVolume = false)
    }

    fun onNewRunClicked() {
        val status = engine.snapshot().status
        if (status == StopwatchStatus.RUNNING || status == StopwatchStatus.PAUSED) {
            _stopwatchState.update { it.copy(pendingDiscardConfirmation = true) }
            return
        }
        performReset()
    }

    fun confirmDiscardSession() {
        _stopwatchState.update { it.copy(pendingDiscardConfirmation = false) }
        performReset()
    }

    fun dismissDiscardDialog() {
        _stopwatchState.update { it.copy(pendingDiscardConfirmation = false) }
    }

    fun confirmStopSession() {
        _stopwatchState.update { it.copy(pendingStopConfirmation = false) }
        finalizeStop(fromVolume = false)
    }

    fun dismissStopConfirmation() {
        _stopwatchState.update { it.copy(pendingStopConfirmation = false) }
    }

    fun saveInterruptedSession() {
        val snapshot = _stopwatchState.value.interruptedSession ?: return
        _stopwatchState.update { it.copy(interruptedSession = null) }
        viewModelScope.launch {
            historyRepository.saveSession(
                distance = snapshot.distance,
                elapsedTimeMs = snapshot.elapsedMs
            )
            preferencesRepository.clearActiveSessionCheckpoint()
        }
    }

    fun resumeInterruptedSession() {
        val snapshot = _stopwatchState.value.interruptedSession ?: return
        engine.restorePaused(snapshot.distance, snapshot.elapsedMs)
        _stopwatchState.update {
            it.copy(
                interruptedSession = null,
                status = StopwatchStatus.PAUSED,
                selectedDistance = snapshot.distance,
                elapsedMs = snapshot.elapsedMs,
                lastCompletedIsPersonalBest = false
            )
        }
        viewModelScope.launch {
            preferencesRepository.saveActiveSessionCheckpoint(
                distance = snapshot.distance,
                accumulatedMs = snapshot.elapsedMs,
                startedElapsedRealtimeMs = 0L,
                isRunning = false
            )
        }
    }

    fun discardInterruptedSession() {
        _stopwatchState.update { it.copy(interruptedSession = null) }
        viewModelScope.launch {
            preferencesRepository.clearActiveSessionCheckpoint()
        }
    }

    fun canInterceptVolumeKeys(isOnHomeScreen: Boolean, isSplashVisible: Boolean): Boolean {
        if (isSplashVisible || !isOnHomeScreen) return false
        if (!settings.value.volumeControlsEnabled) return false
        val state = _stopwatchState.value
        if (state.pendingStopConfirmation || state.pendingDiscardConfirmation || state.interruptedSession != null) {
            return false
        }
        return true
    }

    fun onVolumeUpPressed() {
        if (!settings.value.volumeControlsEnabled) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastVolumeUpAtMs < 140L) return
        lastVolumeUpAtMs = now

        when (engine.snapshot().status) {
            StopwatchStatus.READY -> startSession(fromVolume = true)
            StopwatchStatus.RUNNING -> pauseSession(fromVolume = true)
            StopwatchStatus.PAUSED -> resumeSession(fromVolume = true)
            StopwatchStatus.COMPLETED -> Unit
        }
    }

    fun onVolumeDownPressed() {
        if (!settings.value.volumeControlsEnabled) return
        val now = SystemClock.elapsedRealtime()
        if (now - lastVolumeDownAtMs < 140L) return
        lastVolumeDownAtMs = now

        val status = engine.snapshot().status
        if (status == StopwatchStatus.RUNNING || status == StopwatchStatus.PAUSED) {
            requestStop(fromVolume = true)
        }
    }

    private fun startSession(fromVolume: Boolean) {
        if (!engine.start()) return
        emitHaptic(strong = true)
        val snap = engine.snapshot()
        _stopwatchState.update {
            it.copy(
                status = StopwatchStatus.RUNNING,
                selectedDistance = snap.distance,
                elapsedMs = 0L,
                lastCompletedIsPersonalBest = false
            )
        }
        if (fromVolume) showVolumeBanner(VolumeBannerType.STARTED)
        startLoops(playImmediateTick = true)
        persistCheckpoint(accumulatedMs = 0L, isRunning = true)
    }

    private fun pauseSession(fromVolume: Boolean) {
        if (!engine.pause()) return
        emitHaptic(strong = false)
        stopLoops()
        val snap = engine.snapshot()
        _stopwatchState.update {
            it.copy(
                status = StopwatchStatus.PAUSED,
                elapsedMs = snap.elapsedMs
            )
        }
        if (fromVolume) showVolumeBanner(VolumeBannerType.PAUSED)
        persistCheckpoint(accumulatedMs = snap.elapsedMs, isRunning = false)
    }

    private fun resumeSession(fromVolume: Boolean) {
        if (!engine.resume()) return
        emitHaptic(strong = true)
        val snap = engine.snapshot()
        _stopwatchState.update {
            it.copy(
                status = StopwatchStatus.RUNNING,
                elapsedMs = snap.elapsedMs
            )
        }
        if (fromVolume) showVolumeBanner(VolumeBannerType.RESUMED)
        startLoops(playImmediateTick = false)
        persistCheckpoint(accumulatedMs = snap.elapsedMs, isRunning = true)
    }

    private fun requestStop(fromVolume: Boolean) {
        if (settings.value.stopConfirmation) {
            if (engine.snapshot().status == StopwatchStatus.RUNNING) {
                pauseSession(fromVolume = false)
            }
            _stopwatchState.update { it.copy(pendingStopConfirmation = true) }
        } else {
            finalizeStop(fromVolume = fromVolume)
        }
    }

    private fun finalizeStop(fromVolume: Boolean) {
        stopLoops()
        val finalMs = engine.stop() ?: return
        val distance = engine.snapshot().distance
        emitHaptic(strong = true)

        val currentBestMs = when (distance) {
            SprintDistance.D100M -> personalBest100m.value?.elapsedTimeMs
            SprintDistance.D200M -> personalBest200m.value?.elapsedTimeMs
            SprintDistance.D400M -> personalBest400m.value?.elapsedTimeMs
        }
        val isNewBest = currentBestMs == null || finalMs < currentBestMs

        _stopwatchState.update {
            it.copy(
                status = StopwatchStatus.COMPLETED,
                elapsedMs = finalMs,
                lastCompletedIsPersonalBest = isNewBest
            )
        }
        if (fromVolume) showVolumeBanner(VolumeBannerType.STOPPED)

        viewModelScope.launch {
            historyRepository.saveSession(
                distance = distance,
                elapsedTimeMs = finalMs
            )
            preferencesRepository.clearActiveSessionCheckpoint()
        }
    }

    private fun performReset() {
        stopLoops()
        engine.reset()
        emitHaptic(strong = false)
        _stopwatchState.update {
            it.copy(
                status = StopwatchStatus.READY,
                elapsedMs = 0L,
                lastCompletedIsPersonalBest = false
            )
        }
        viewModelScope.launch {
            preferencesRepository.clearActiveSessionCheckpoint()
        }
    }

    private fun startLoops(playImmediateTick: Boolean) {
        timerLoopJob?.cancel()
        tickLoopJob?.cancel()

        timerLoopJob = viewModelScope.launch {
            while (isActive) {
                val currentMs = engine.currentElapsedMs()
                _stopwatchState.update { state ->
                    if (state.status == StopwatchStatus.RUNNING) {
                        state.copy(elapsedMs = currentMs)
                    } else {
                        state
                    }
                }
                delay(16L)
            }
        }

        tickLoopJob = viewModelScope.launch {
            if (playImmediateTick) {
                val cfg = settings.value
                if (cfg.tickSoundEnabled) {
                    tickSoundPlayer.playTick(cfg.tickVolume.gain)
                }
            }
            var lastTickedSecond = engine.currentElapsedMs() / 1000L
            while (isActive) {
                val elapsed = engine.currentElapsedMs()
                val nextSecond = lastTickedSecond + 1L
                val waitMs = (nextSecond * 1000L - elapsed).coerceAtLeast(15L)
                delay(waitMs)
                if (!isActive || engine.snapshot().status != StopwatchStatus.RUNNING) break
                val afterWaitElapsed = engine.currentElapsedMs()
                val currentSec = afterWaitElapsed / 1000L
                if (currentSec > lastTickedSecond) {
                    lastTickedSecond = currentSec
                    val cfg = settings.value
                    if (cfg.tickSoundEnabled) {
                        tickSoundPlayer.playTick(cfg.tickVolume.gain)
                    }
                }
            }
        }
    }

    private fun stopLoops() {
        timerLoopJob?.cancel()
        timerLoopJob = null
        tickLoopJob?.cancel()
        tickLoopJob = null
        tickSoundPlayer.stopAll()
    }

    private fun persistCheckpoint(accumulatedMs: Long, isRunning: Boolean) {
        val distance = engine.snapshot().distance
        val startedRealtimeMs = if (isRunning) SystemClock.elapsedRealtime() else 0L
        viewModelScope.launch {
            preferencesRepository.saveActiveSessionCheckpoint(
                distance = distance,
                accumulatedMs = accumulatedMs,
                startedElapsedRealtimeMs = startedRealtimeMs,
                isRunning = isRunning
            )
        }
    }

    private fun showVolumeBanner(type: VolumeBannerType) {
        bannerJob?.cancel()
        val id = SystemClock.elapsedRealtimeNanos()
        _stopwatchState.update { it.copy(volumeBanner = VolumeBannerMessage(id = id, type = type)) }
        bannerJob = viewModelScope.launch {
            delay(2200L)
            _stopwatchState.update { state ->
                if (state.volumeBanner?.id == id) state.copy(volumeBanner = null) else state
            }
        }
    }

    private fun emitHaptic(strong: Boolean) {
        if (settings.value.hapticFeedbackEnabled) {
            _feedbackEvents.tryEmit(
                if (strong) UiFeedbackEvent.HapticStrong else UiFeedbackEvent.HapticTap
            )
        }
    }

    // History Actions
    fun setHistoryFilter(filter: HistoryFilter) {
        emitHaptic(strong = false)
        _historyFilter.value = filter
    }

    fun updateSessionNotes(sessionId: Long, notes: String?) {
        viewModelScope.launch {
            historyRepository.updateSessionNotes(sessionId, notes)
        }
    }

    fun deleteSession(sessionId: Long) {
        emitHaptic(strong = false)
        viewModelScope.launch {
            historyRepository.deleteSession(sessionId)
        }
    }

    fun clearAllHistory() {
        emitHaptic(strong = true)
        viewModelScope.launch {
            historyRepository.clearAllHistory()
        }
    }

    // Settings Actions
    fun setThemeMode(mode: ThemeMode) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setTickSoundEnabled(enabled: Boolean) {
        emitHaptic(strong = false)
        if (!enabled) tickSoundPlayer.stopAll()
        viewModelScope.launch { preferencesRepository.setTickSoundEnabled(enabled) }
    }

    fun setTickVolume(volume: TickVolume) {
        emitHaptic(strong = false)
        viewModelScope.launch {
            preferencesRepository.setTickVolume(volume)
            if (settings.value.tickSoundEnabled) {
                tickSoundPlayer.playTick(volume.gain)
            }
        }
    }

    fun setDefaultDistance(distance: SprintDistance) {
        emitHaptic(strong = false)
        viewModelScope.launch {
            preferencesRepository.setDefaultDistance(distance)
            if (engine.snapshot().status == StopwatchStatus.READY) {
                engine.selectDistance(distance)
                _stopwatchState.update { it.copy(selectedDistance = distance) }
            }
        }
    }

    fun setVolumeControlsEnabled(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setVolumeControlsEnabled(enabled) }
    }

    fun setStopConfirmation(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setStopConfirmation(enabled) }
    }

    fun setKeepScreenAwake(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setKeepScreenAwake(enabled) }
    }

    fun setShowCentiseconds(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setShowCentiseconds(enabled) }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        emitHaptic(strong = false)
        viewModelScope.launch { preferencesRepository.setAnimationsEnabled(enabled) }
    }

    fun setHapticFeedbackEnabled(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticFeedbackEnabled(enabled) }
    }

    fun resetSettings() {
        emitHaptic(strong = true)
        viewModelScope.launch {
            preferencesRepository.resetSettings()
            if (engine.snapshot().status == StopwatchStatus.READY) {
                engine.selectDistance(SprintDistance.D100M)
                _stopwatchState.update { it.copy(selectedDistance = SprintDistance.D100M) }
            }
        }
    }

    override fun onCleared() {
        stopLoops()
        super.onCleared()
    }

    class Factory(
        private val engine: StopwatchEngine,
        private val historyRepository: HistoryRepository,
        private val preferencesRepository: PreferencesRepository,
        private val tickSoundPlayer: TickSoundPlayer
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return AthletimerViewModel(
                engine = engine,
                historyRepository = historyRepository,
                preferencesRepository = preferencesRepository,
                tickSoundPlayer = tickSoundPlayer
            ) as T
        }
    }
}
