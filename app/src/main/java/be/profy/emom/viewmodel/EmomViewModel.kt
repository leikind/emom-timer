package be.profy.emom.viewmodel

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import be.profy.emom.audio.SignalPlayer
import be.profy.emom.core.Finished
import be.profy.emom.core.InPrep
import be.profy.emom.core.InRound
import be.profy.emom.core.MS_PER_SECOND
import be.profy.emom.core.PREP_MS
import be.profy.emom.core.PREP_SECONDS
import be.profy.emom.core.TimerClock
import be.profy.emom.core.WorkoutPlan
import be.profy.emom.core.WorkoutPosition
import be.profy.emom.core.clampRoundSeconds
import be.profy.emom.core.clampRounds
import be.profy.emom.core.isSpecialWarningDue
import be.profy.emom.core.warningSecond
import be.profy.emom.core.workoutPosition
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

class EmomViewModel(
    application: Application,
) : AndroidViewModel(application) {
    private val prefs = PrefsRepository(application)
    private val signalPlayer = SignalPlayer()
    private val background = WorkoutBackground(application)

    private val _uiState =
        MutableStateFlow(
            UiState(
                minutesInput = prefs.getLastMinutes().toString(),
                roundSecondsInput = prefs.getLastRoundSeconds().toString(),
                soundEnabled = prefs.isSoundEnabled(),
                specialEnabled = prefs.isSpecialSetEnabled(),
                specialName = prefs.getSpecialSetName(),
                specialEvery = prefs.getSpecialSetEvery(),
                totalWorkouts = prefs.getTotalWorkouts(),
                totalWorkoutMinutes = prefs.getTotalMinutes(),
            ),
        )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null

    private lateinit var plan: WorkoutPlan
    private lateinit var clock: TimerClock

    // Which of the 3-2-1 warning seconds have already fired for the current prep/round window.
    private val warnedSeconds = mutableSetOf<Int>()

    // Whether the heads-up for an upcoming special set has already fired in this round.
    private var specialAnnounced = false

    fun onMinutesInputChange(value: String) {
        if (value.length <= MAX_INPUT_DIGITS && value.all { it.isDigit() }) {
            _uiState.update { it.copy(minutesInput = value) }
        }
    }

    fun onRoundSecondsInputChange(value: String) {
        if (value.length <= MAX_INPUT_DIGITS && value.all { it.isDigit() }) {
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
        val minutes =
            _uiState.value.minutesInput
                .toIntOrNull()
                ?.let(::clampRounds) ?: return
        val roundSeconds =
            _uiState.value.roundSecondsInput
                .toIntOrNull()
                ?.let(::clampRoundSeconds) ?: return
        prefs.setLastMinutes(minutes)
        prefs.setLastRoundSeconds(roundSeconds)
        val specialName = _uiState.value.specialName.trim()
        prefs.setSpecialSetName(specialName)
        plan =
            WorkoutPlan(
                rounds = minutes,
                roundMs = roundSeconds * MS_PER_SECOND,
                specialEnabled = _uiState.value.specialEnabled,
                specialEvery = _uiState.value.specialEvery,
            )
        warnedSeconds.clear()
        specialAnnounced = false
        clock = TimerClock(startedAt = SystemClock.elapsedRealtime())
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
        background.start(PREP_MS, plan.totalMs)
        runTimerLoop()
    }

    private fun runTimerLoop() {
        timerJob?.cancel()
        timerJob =
            viewModelScope.launch {
                while (isActive) {
                    tick()
                    delay(TICK_MS)
                }
            }
    }

    private fun tick() {
        val state = _uiState.value
        if (state.isPaused || state.phase !in ACTIVE_PHASES) return

        val position = workoutPosition(plan, clock.elapsed(SystemClock.elapsedRealtime()))
        if (position is InRound && (state.phase == Phase.PREP || position.round != state.currentMinute)) {
            warnedSeconds.clear()
            specialAnnounced = false
            playStartTone()
            background.show(WorkoutStatus.Round(position.round, plan.rounds), position.leftMs)
        }
        warningSecond(plan, position)?.let { if (warnedSeconds.add(it)) playWarningBeep() }
        if (!specialAnnounced && isSpecialWarningDue(plan, position)) {
            specialAnnounced = true
            playSpecialWarning()
        }
        show(position)
    }

    private fun show(position: WorkoutPosition) {
        when (position) {
            is InPrep -> {
                _uiState.update { it.copy(prepSecondsLeft = position.secondsLeft) }
            }

            is InRound -> {
                _uiState.update {
                    it.copy(
                        phase = Phase.RUNNING,
                        currentMinute = position.round,
                        minuteProgress = position.progress,
                        minuteSecondsElapsed = position.secondsElapsed,
                        minuteSecondsLeft = position.secondsLeft,
                        prepSecondsLeft = 0,
                    )
                }
            }

            Finished -> {
                finish()
            }
        }
    }

    private fun finish() {
        timerJob?.cancel()
        background.stop()
        prefs.recordCompletedWorkout(plan.minutes)
        _uiState.update {
            it.copy(
                phase = Phase.FINISHED,
                minuteProgress = 1f,
                completedMinutes = plan.minutes,
                totalWorkouts = prefs.getTotalWorkouts(),
                totalWorkoutMinutes = prefs.getTotalMinutes(),
            )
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

    fun toggleSound() {
        val enabled = !_uiState.value.soundEnabled
        prefs.setSoundEnabled(enabled)
        _uiState.update { it.copy(soundEnabled = enabled) }
    }

    fun pause() {
        val state = _uiState.value
        if (state.phase !in ACTIVE_PHASES || state.isPaused) return
        clock = clock.pause(SystemClock.elapsedRealtime())
        _uiState.update { it.copy(isPaused = true) }
        background.pause(status())
    }

    fun resume() {
        if (!_uiState.value.isPaused) return
        val now = SystemClock.elapsedRealtime()
        clock = clock.resume(now)
        _uiState.update { it.copy(isPaused = false) }
        val elapsedMs = clock.elapsed(now)
        val leftMs =
            when (val position = workoutPosition(plan, elapsedMs)) {
                is InPrep -> position.leftMs
                is InRound -> position.leftMs
                Finished -> 0L
            }
        background.resume(status(), leftMs, plan.totalMs - elapsedMs)
    }

    private fun status(): WorkoutStatus {
        val state = _uiState.value
        return if (state.phase == Phase.PREP) {
            WorkoutStatus.Prep
        } else {
            WorkoutStatus.Round(state.currentMinute, state.totalMinutes)
        }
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

    private fun freshSetupState() =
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

    override fun onCleared() {
        timerJob?.cancel()
        background.stop()
        signalPlayer.release()
    }

    companion object {
        private const val TICK_MS = 100L
        private const val MAX_INPUT_DIGITS = 4
        private val ACTIVE_PHASES = setOf(Phase.PREP, Phase.RUNNING)
    }
}
