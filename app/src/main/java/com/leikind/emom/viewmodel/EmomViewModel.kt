package com.leikind.emom.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.leikind.emom.audio.SignalPlayer
import com.leikind.emom.data.PrefsRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

enum class Phase { SETUP, PREP, RUNNING, FINISHED }

data class UiState(
    val phase: Phase = Phase.SETUP,
    val minutesInput: String = "",
    val totalMinutes: Int = 0,
    val currentMinute: Int = 1,
    val minuteProgress: Float = 0f,
    val minuteSecondsElapsed: Int = 0,
    val prepSecondsLeft: Int = 0,
    val isPaused: Boolean = false,
)

class EmomViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PrefsRepository(application)
    private val signalPlayer = SignalPlayer()

    private val _uiState = MutableStateFlow(UiState(minutesInput = prefs.getLastMinutes().toString()))
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    // elapsedRealtime() timestamp at which the current prep countdown / minute ends.
    private var phaseDeadline: Long = 0L
    private var pausedAt: Long = 0L

    // Which of the 3-2-1 warning seconds have already fired for the current prep/minute window.
    private val warnedSeconds = mutableSetOf<Int>()

    fun onMinutesInputChange(value: String) {
        if (value.length <= 4 && value.all { it.isDigit() }) {
            _uiState.update { it.copy(minutesInput = value) }
        }
    }

    fun start() {
        val minutes = _uiState.value.minutesInput.toIntOrNull()?.coerceIn(1, 999) ?: return
        prefs.setLastMinutes(minutes)
        warnedSeconds.clear()
        phaseDeadline = SystemClock.elapsedRealtime() + PREP_MS
        _uiState.update {
            it.copy(
                phase = Phase.PREP,
                totalMinutes = minutes,
                currentMinute = 1,
                minuteProgress = 0f,
                prepSecondsLeft = PREP_SECONDS,
                isPaused = false,
            )
        }
        runTimerLoop()
    }

    private fun runTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (isActive) {
                tick()
                delay(TICK_MS)
            }
        }
    }

    private fun tick() {
        val state = _uiState.value
        if (state.isPaused) return

        val now = SystemClock.elapsedRealtime()
        val msLeft = phaseDeadline - now

        when (state.phase) {
            Phase.PREP -> tickCountdown(msLeft, now, isPrep = true, state = state)
            Phase.RUNNING -> tickCountdown(msLeft, now, isPrep = false, state = state)
            else -> Unit
        }
    }

    private fun tickCountdown(msLeft: Long, now: Long, isPrep: Boolean, state: UiState) {
        val secondsLeft = ((msLeft + 999) / 1000).toInt().coerceAtLeast(0)
        if (secondsLeft in 1..WARNING_SECONDS && warnedSeconds.add(secondsLeft)) {
            signalPlayer.playWarningBeep()
        }

        if (msLeft > 0) {
            if (isPrep) {
                _uiState.update { it.copy(prepSecondsLeft = secondsLeft) }
            } else {
                val progress = 1f - (msLeft.toFloat() / MINUTE_MS)
                val elapsedSeconds = ((MINUTE_MS - msLeft) / 1000).toInt().coerceIn(0, 59)
                _uiState.update {
                    it.copy(minuteProgress = progress.coerceIn(0f, 1f), minuteSecondsElapsed = elapsedSeconds)
                }
            }
            return
        }

        // Deadline reached: advance to the next segment.
        warnedSeconds.clear()
        if (isPrep) {
            signalPlayer.playStartTone()
            phaseDeadline = now + MINUTE_MS
            _uiState.update {
                it.copy(
                    phase = Phase.RUNNING,
                    currentMinute = 1,
                    minuteProgress = 0f,
                    minuteSecondsElapsed = 0,
                    prepSecondsLeft = 0,
                )
            }
            return
        }

        val nextMinute = state.currentMinute + 1
        if (nextMinute > state.totalMinutes) {
            timerJob?.cancel()
            _uiState.update { it.copy(phase = Phase.FINISHED, minuteProgress = 1f) }
        } else {
            signalPlayer.playStartTone()
            phaseDeadline = now + MINUTE_MS
            _uiState.update { it.copy(currentMinute = nextMinute, minuteProgress = 0f, minuteSecondsElapsed = 0) }
        }
    }

    fun pause() {
        val state = _uiState.value
        if (state.phase !in ACTIVE_PHASES || state.isPaused) return
        pausedAt = SystemClock.elapsedRealtime()
        _uiState.update { it.copy(isPaused = true) }
    }

    fun resume() {
        if (!_uiState.value.isPaused) return
        val pausedDuration = SystemClock.elapsedRealtime() - pausedAt
        phaseDeadline += pausedDuration
        _uiState.update { it.copy(isPaused = false) }
    }

    fun stop() {
        timerJob?.cancel()
        warnedSeconds.clear()
        _uiState.value = UiState(minutesInput = prefs.getLastMinutes().toString())
    }

    fun acknowledgeFinished() {
        timerJob?.cancel()
        _uiState.value = UiState(minutesInput = prefs.getLastMinutes().toString())
    }

    override fun onCleared() {
        timerJob?.cancel()
        signalPlayer.release()
    }

    companion object {
        private const val TICK_MS = 100L
        private const val PREP_SECONDS = 10
        private const val PREP_MS = PREP_SECONDS * 1000L
        private const val MINUTE_MS = 60_000L
        private const val WARNING_SECONDS = 3
        private val ACTIVE_PHASES = setOf(Phase.PREP, Phase.RUNNING)
    }
}
