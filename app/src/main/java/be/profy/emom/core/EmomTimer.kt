package be.profy.emom.core

import kotlin.math.roundToInt

const val MS_PER_SECOND = 1_000L
const val MS_PER_MINUTE = 60_000L
const val PREP_SECONDS = 10
const val PREP_MS = PREP_SECONDS * MS_PER_SECOND
const val SPECIAL_WARNING_FRACTION = 0.75f
const val MIN_ROUNDS = 1
const val MAX_ROUNDS = 999
const val MIN_ROUND_SECONDS = 5
const val MAX_ROUND_SECONDS = 3600

private const val WARNING_SECONDS = 3

data class WorkoutPlan(
    val rounds: Int,
    val roundMs: Long,
    val specialEnabled: Boolean = false,
    val specialEvery: Int = 0,
) {
    val totalMs: Long get() = PREP_MS + rounds * roundMs
    val minutes: Int get() = (rounds * roundMs / MS_PER_MINUTE.toFloat()).roundToInt()
}

sealed interface WorkoutPosition

data class InPrep(
    val leftMs: Long,
    val secondsLeft: Int,
) : WorkoutPosition

data class InRound(
    val round: Int,
    val leftMs: Long,
    val secondsElapsed: Int,
    val secondsLeft: Int,
    val progress: Float,
) : WorkoutPosition

data object Finished : WorkoutPosition

fun clampRounds(rounds: Int): Int = rounds.coerceIn(MIN_ROUNDS, MAX_ROUNDS)

fun clampRoundSeconds(seconds: Int): Int = seconds.coerceIn(MIN_ROUND_SECONDS, MAX_ROUND_SECONDS)

fun workoutPosition(
    plan: WorkoutPlan,
    elapsedMs: Long,
): WorkoutPosition {
    if (elapsedMs < PREP_MS) {
        val leftMs = PREP_MS - elapsedMs
        return InPrep(leftMs, secondsLeft(leftMs))
    }
    if (elapsedMs >= plan.totalMs) return Finished
    val inRounds = elapsedMs - PREP_MS
    val inRound = inRounds % plan.roundMs
    val leftMs = plan.roundMs - inRound
    return InRound(
        round = (inRounds / plan.roundMs).toInt() + 1,
        leftMs = leftMs,
        secondsElapsed = (inRound / MS_PER_SECOND).toInt(),
        secondsLeft = secondsLeft(leftMs),
        progress = 1f - leftMs.toFloat() / plan.roundMs,
    )
}

// The 3-2-1 warning announces the next round, so the last round gets none.
fun warningSecond(
    plan: WorkoutPlan,
    position: WorkoutPosition,
): Int? =
    when (position) {
        is InPrep -> position.secondsLeft
        is InRound -> position.secondsLeft.takeIf { position.round < plan.rounds }
        Finished -> null
    }?.takeIf { it in 1..WARNING_SECONDS }

fun isSpecialRound(
    round: Int,
    specialEnabled: Boolean,
    specialEvery: Int,
): Boolean = specialEnabled && specialEvery > 0 && round % specialEvery == 0

fun isSpecialWarningDue(
    plan: WorkoutPlan,
    position: WorkoutPosition,
): Boolean =
    position is InRound &&
        position.round < plan.rounds &&
        position.progress >= SPECIAL_WARNING_FRACTION &&
        isSpecialRound(position.round + 1, plan.specialEnabled, plan.specialEvery)

private fun secondsLeft(leftMs: Long): Int = ((leftMs + MS_PER_SECOND - 1) / MS_PER_SECOND).toInt()

data class TimerClock(
    val startedAt: Long,
    val pausedMs: Long = 0,
    val pausedAt: Long? = null,
) {
    fun elapsed(now: Long): Long = (pausedAt ?: now) - startedAt - pausedMs

    fun pause(now: Long): TimerClock = if (pausedAt != null) this else copy(pausedAt = now)

    fun resume(now: Long): TimerClock =
        pausedAt?.let { copy(pausedMs = pausedMs + (now - it), pausedAt = null) } ?: this
}
