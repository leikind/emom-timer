package be.profy.emom.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import be.profy.emom.audio.SignalPlayer
import be.profy.emom.data.PrefsRepository
import be.profy.emom.timer.WorkoutBackground
import be.profy.emom.timer.WorkoutStatus
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

enum class Phase { SETUP, PREP, RUNNING, FINISHED }

data class UiState(
    val phase: Phase = Phase.SETUP,
    val minutesInput: String = "",
    val roundSecondsInput: String = "",
    val totalMinutes: Int = 0,
    val currentMinute: Int = 1,
    val minuteProgress: Float = 0f,
    val minuteSecondsElapsed: Int = 0,
    val minuteSecondsLeft: Int = 0,
    val prepSecondsLeft: Int = 0,
    val isPaused: Boolean = false,
    val soundEnabled: Boolean = true,
    val specialEnabled: Boolean = false,
    val specialName: String = "",
    val specialEvery: Int = PrefsRepository.DEFAULT_SPECIAL_EVERY,
    val completedMinutes: Int = 0,
    val totalWorkouts: Int = 0,
    val totalWorkoutMinutes: Int = 0,
)

class EmomViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = PrefsRepository(application)
    private val signalPlayer = SignalPlayer()
    private val background = WorkoutBackground(application)

    private val _uiState = MutableStateFlow(
        UiState(
            minutesInput = prefs.getLastMinutes().toString(),
            roundSecondsInput = prefs.getLastRoundSeconds().toString(),
            soundEnabled = prefs.isSoundEnabled(),
            specialEnabled = prefs.isSpecialSetEnabled(),
            specialName = prefs.getSpecialSetName(),
            specialEvery = prefs.getSpecialSetEvery(),
            totalWorkouts = prefs.getTotalWorkouts(),
            totalWorkoutMinutes = prefs.getTotalMinutes(),
        )
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    // elapsedRealtime() timestamp at which the current prep countdown / round ends.
    private var phaseDeadline: Long = 0L
    private var pausedAt: Long = 0L

    // Duration of one round, in milliseconds. Set from user input at start().
    private var roundDurationMs: Long = PrefsRepository.DEFAULT_ROUND_SECONDS * 1000L

    // Which of the 3-2-1 warning seconds have already fired for the current prep/round window.
    private val warnedSeconds = mutableSetOf<Int>()

    // Whether the heads-up for an upcoming special set has already fired in this round.
    private var specialAnnounced = false

    fun onMinutesInputChange(value: String) {
        if (value.length <= 4 && value.all { it.isDigit() }) {
            _uiState.update { it.copy(minutesInput = value) }
        }
    }

    fun onRoundSecondsInputChange(value: String) {
        if (value.length <= 4 && value.all { it.isDigit() }) {
            _uiState.update { it.copy(roundSecondsInput = value) }
        }
    }

    // Persisted as they are edited, the way the sound toggle is, so the configuration
    // survives leaving the setup screen without ever starting a workout.
    fun onSpecialEnabledChange(enabled: Boolean) {
        prefs.setSpecialSetEnabled(enabled)
        _uiState.update { it.copy(specialEnabled = enabled) }
    }

    fun onSpecialNameChange(value: String) {
        if (value.length <= PrefsRepository.MAX_SPECIAL_NAME_LENGTH) {
            prefs.setSpecialSetName(value)
            _uiState.update { it.copy(specialName = value) }
        }
    }

    fun onSpecialEveryChange(every: Int) {
        prefs.setSpecialSetEvery(every)
        _uiState.update { it.copy(specialEvery = every) }
    }

    fun start() {
        val minutes = _uiState.value.minutesInput.toIntOrNull()?.coerceIn(1, 999) ?: return
        val roundSeconds = _uiState.value.roundSecondsInput.toIntOrNull()
            ?.coerceIn(MIN_ROUND_SECONDS, MAX_ROUND_SECONDS) ?: return
        prefs.setLastMinutes(minutes)
        prefs.setLastRoundSeconds(roundSeconds)
        val specialName = _uiState.value.specialName.trim()
        prefs.setSpecialSetName(specialName)
        roundDurationMs = roundSeconds * 1000L
        warnedSeconds.clear()
        specialAnnounced = false
        phaseDeadline = SystemClock.elapsedRealtime() + PREP_MS
        _uiState.update {
            it.copy(
                phase = Phase.PREP,
                specialName = specialName,
                totalMinutes = minutes,
                currentMinute = 1,
                minuteProgress = 0f,
                minuteSecondsElapsed = 0,
                minuteSecondsLeft = 0,
                prepSecondsLeft = PREP_SECONDS,
                isPaused = false,
            )
        }
        background.start(PREP_MS, PREP_MS + minutes * roundDurationMs)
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

    private fun playWarningBeep() {
        if (_uiState.value.soundEnabled) signalPlayer.playWarningBeep()
    }

    private fun playStartTone() {
        if (_uiState.value.soundEnabled) signalPlayer.playStartTone()
    }

    private fun playSpecialWarning() {
        if (_uiState.value.soundEnabled) signalPlayer.playSpecialWarning()
    }

    private fun nextRoundIsSpecial(state: UiState): Boolean =
        state.specialEnabled &&
            state.specialEvery > 0 &&
            state.currentMinute < state.totalMinutes &&
            (state.currentMinute + 1) % state.specialEvery == 0

    private fun tickCountdown(msLeft: Long, now: Long, isPrep: Boolean, state: UiState) {
        val secondsLeft = ((msLeft + 999) / 1000).toInt().coerceAtLeast(0)
        // The 3-2-1 warning announces the next round, so the final round gets none.
        val isLastRound = !isPrep && state.currentMinute >= state.totalMinutes
        if (!isLastRound && secondsLeft in 1..WARNING_SECONDS && warnedSeconds.add(secondsLeft)) {
            playWarningBeep()
        }

        if (msLeft > 0) {
            if (isPrep) {
                _uiState.update { it.copy(prepSecondsLeft = secondsLeft) }
            } else {
                val progress = 1f - (msLeft.toFloat() / roundDurationMs)
                val maxElapsedSeconds = (roundDurationMs / 1000).toInt().coerceAtLeast(1) - 1
                val elapsedSeconds = ((roundDurationMs - msLeft) / 1000).toInt().coerceIn(0, maxElapsedSeconds)
                if (!specialAnnounced &&
                    progress >= SPECIAL_WARNING_FRACTION &&
                    nextRoundIsSpecial(state)
                ) {
                    specialAnnounced = true
                    playSpecialWarning()
                }
                _uiState.update {
                    it.copy(
                        minuteProgress = progress.coerceIn(0f, 1f),
                        minuteSecondsElapsed = elapsedSeconds,
                        minuteSecondsLeft = secondsLeft,
                    )
                }
            }
            return
        }

        // Deadline reached: advance to the next segment.
        warnedSeconds.clear()
        specialAnnounced = false
        if (isPrep) {
            playStartTone()
            phaseDeadline = now + roundDurationMs
            _uiState.update {
                it.copy(
                    phase = Phase.RUNNING,
                    currentMinute = 1,
                    minuteProgress = 0f,
                    minuteSecondsElapsed = 0,
                    minuteSecondsLeft = 0,
                    prepSecondsLeft = 0,
                )
            }
            background.show(status(), roundDurationMs)
            return
        }

        val nextMinute = state.currentMinute + 1
        if (nextMinute > state.totalMinutes) {
            timerJob?.cancel()
            background.stop()
            val completedMinutes = (state.totalMinutes * roundDurationMs / 60_000f).roundToInt()
            prefs.recordCompletedWorkout(completedMinutes)
            _uiState.update {
                it.copy(
                    phase = Phase.FINISHED,
                    minuteProgress = 1f,
                    completedMinutes = completedMinutes,
                    totalWorkouts = prefs.getTotalWorkouts(),
                    totalWorkoutMinutes = prefs.getTotalMinutes(),
                )
            }
        } else {
            playStartTone()
            phaseDeadline = now + roundDurationMs
            _uiState.update { it.copy(currentMinute = nextMinute, minuteProgress = 0f, minuteSecondsElapsed = 0, minuteSecondsLeft = 0) }
            background.show(status(), roundDurationMs)
        }
    }

    fun toggleSound() {
        val enabled = !_uiState.value.soundEnabled
        prefs.setSoundEnabled(enabled)
        _uiState.update { it.copy(soundEnabled = enabled) }
    }

    fun pause() {
        val state = _uiState.value
        if (state.phase !in ACTIVE_PHASES || state.isPaused) return
        pausedAt = SystemClock.elapsedRealtime()
        _uiState.update { it.copy(isPaused = true) }
        background.pause(status())
    }

    fun resume() {
        if (!_uiState.value.isPaused) return
        val pausedDuration = SystemClock.elapsedRealtime() - pausedAt
        phaseDeadline += pausedDuration
        _uiState.update { it.copy(isPaused = false) }
        val leftMs = phaseDeadline - SystemClock.elapsedRealtime()
        background.resume(status(), leftMs, leftMs + roundsAfterCurrentPhase() * roundDurationMs)
    }

    private fun status(): WorkoutStatus {
        val state = _uiState.value
        return if (state.phase == Phase.PREP) {
            WorkoutStatus.Prep
        } else {
            WorkoutStatus.Round(state.currentMinute, state.totalMinutes)
        }
    }

    private fun roundsAfterCurrentPhase(): Int {
        val state = _uiState.value
        return if (state.phase == Phase.PREP) state.totalMinutes else state.totalMinutes - state.currentMinute
    }

    fun stop() {
        timerJob?.cancel()
        background.stop()
        warnedSeconds.clear()
        specialAnnounced = false
        _uiState.value = freshSetupState()
    }

    fun acknowledgeFinished() {
        timerJob?.cancel()
        _uiState.value = freshSetupState()
    }

    private fun freshSetupState() = UiState(
        minutesInput = prefs.getLastMinutes().toString(),
        roundSecondsInput = prefs.getLastRoundSeconds().toString(),
        soundEnabled = prefs.isSoundEnabled(),
        specialEnabled = prefs.isSpecialSetEnabled(),
        specialName = prefs.getSpecialSetName(),
        specialEvery = prefs.getSpecialSetEvery(),
        totalWorkouts = prefs.getTotalWorkouts(),
        totalWorkoutMinutes = prefs.getTotalMinutes(),
    )

    override fun onCleared() {
        timerJob?.cancel()
        background.stop()
        signalPlayer.release()
    }

    companion object {
        private const val TICK_MS = 100L
        private const val PREP_SECONDS = 10
        private const val PREP_MS = PREP_SECONDS * 1000L
        private const val WARNING_SECONDS = 3
        // Shared with WorkoutScreen: the heads-up covers the last quarter of the round.
        const val SPECIAL_WARNING_FRACTION = 0.75f
        private const val MIN_ROUND_SECONDS = 5
        private const val MAX_ROUND_SECONDS = 3600
        private val ACTIVE_PHASES = setOf(Phase.PREP, Phase.RUNNING)
    }
}
