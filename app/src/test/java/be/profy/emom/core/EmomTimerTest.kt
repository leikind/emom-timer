package be.profy.emom.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EmomTimerTest {
    private val plan = WorkoutPlan(rounds = 6, roundMs = 60_000)

    private fun at(
        round: Int,
        inRoundMs: Long,
    ) = PREP_MS + (round - 1) * 60_000L + inRoundMs

    private fun roundAt(
        elapsedMs: Long,
        plan: WorkoutPlan = this.plan,
    ) = workoutPosition(plan, elapsedMs) as InRound

    private fun warningsIn(round: Int) =
        (0L until 60_000L step 100).mapNotNull { warningSecond(plan, roundAt(at(round, it))) }.distinct()

    private fun specialWarningRounds(plan: WorkoutPlan) =
        (1..plan.rounds).filter { isSpecialWarningDue(plan, roundAt(at(it, 59_999), plan)) }

    @Test
    fun `at start the full preparation countdown is left`() {
        assertEquals(InPrep(10_000, 10), workoutPosition(plan, 0))
    }

    @Test
    fun `preparation seconds round up`() {
        assertEquals(InPrep(9_999, 10), workoutPosition(plan, 1))
        assertEquals(InPrep(9_000, 9), workoutPosition(plan, 1_000))
    }

    @Test
    fun `just before the end of the preparation one second shows`() {
        assertEquals(InPrep(1, 1), workoutPosition(plan, PREP_MS - 1))
    }

    @Test
    fun `exactly at the end of the preparation round 1 starts`() {
        assertEquals(InRound(1, 60_000, 0, 60, 0f), workoutPosition(plan, PREP_MS))
    }

    @Test
    fun `halfway through a round`() {
        assertEquals(InRound(2, 30_000, 30, 30, 0.5f), workoutPosition(plan, at(2, 30_000)))
    }

    @Test
    fun `just before each round change the round has 1 ms left`() {
        for (round in 1..plan.rounds) {
            val position = roundAt(at(round, 59_999))
            assertEquals(round, position.round)
            assertEquals(1, position.leftMs)
            assertEquals(59, position.secondsElapsed)
            assertEquals(1, position.secondsLeft)
        }
    }

    @Test
    fun `exactly at each round change the next round starts from zero`() {
        for (round in 1 until plan.rounds) {
            assertEquals(InRound(round + 1, 60_000, 0, 60, 0f), workoutPosition(plan, at(round, 60_000)))
        }
    }

    @Test
    fun `a jump over several rounds lands in the right round`() {
        assertEquals(1, roundAt(at(1, 5_000)).round)
        assertEquals(InRound(5, 45_000, 15, 45, 0.25f), workoutPosition(plan, at(5, 15_000)))
    }

    @Test
    fun `just before the end the last round is running`() {
        assertEquals(6, roundAt(plan.totalMs - 1).round)
    }

    @Test
    fun `at and after the end the workout is finished`() {
        assertEquals(Finished, workoutPosition(plan, plan.totalMs))
        assertEquals(Finished, workoutPosition(plan, plan.totalMs + 3_600_000))
    }

    @Test
    fun `a workout of one round`() {
        val single = WorkoutPlan(rounds = 1, roundMs = 5_000)
        assertEquals(InRound(1, 1, 4, 1, 1f - 1f / 5_000), workoutPosition(single, 14_999))
        assertEquals(Finished, workoutPosition(single, 15_000))
    }

    @Test
    fun `the longest workout does not overflow`() {
        val longest = WorkoutPlan(rounds = MAX_ROUNDS, roundMs = MAX_ROUND_SECONDS * 1000L)
        assertEquals(999, roundAt(longest.totalMs - 1, longest).round)
        assertEquals(59_940, longest.minutes)
    }

    @Test
    fun `workout minutes come from the round length and are rounded`() {
        assertEquals(1, WorkoutPlan(rounds = 3, roundMs = 20_000).minutes)
        assertEquals(10, WorkoutPlan(rounds = 20, roundMs = 30_000).minutes)
        assertEquals(0, WorkoutPlan(rounds = 2, roundMs = 8_000).minutes)
    }

    @Test
    fun `clock counts from start`() {
        assertEquals(5_000, TimerClock(startedAt = 1_000).elapsed(6_000))
    }

    @Test
    fun `a pause holds the position`() {
        val paused = TimerClock(startedAt = 0).pause(at(2, 10_000))
        assertEquals(roundAt(at(2, 10_000)), workoutPosition(plan, paused.elapsed(at(5, 0))))
    }

    @Test
    fun `after a pause the round is the elapsed time minus the paused time`() {
        val clock = TimerClock(startedAt = 0).pause(at(2, 10_000)).resume(at(2, 10_000) + 200_000)
        assertEquals(at(2, 10_000), clock.elapsed(at(2, 10_000) + 200_000))
        assertEquals(3, roundAt(clock.elapsed(at(3, 0) + 200_000)).round)
        assertEquals(2, roundAt(clock.elapsed(at(3, 0) + 199_999)).round)
    }

    @Test
    fun `a pause during the preparation holds it`() {
        val clock = TimerClock(startedAt = 0).pause(4_000)
        assertEquals(InPrep(6_000, 6), workoutPosition(plan, clock.elapsed(90_000)))
        assertEquals(InPrep(5_000, 5), workoutPosition(plan, clock.resume(90_000).elapsed(91_000)))
    }

    @Test
    fun `two pauses add up`() {
        val clock =
            TimerClock(startedAt = 0)
                .pause(10_000)
                .resume(20_000)
                .pause(30_000)
                .resume(45_000)
        assertEquals(35_000, clock.elapsed(60_000))
    }

    @Test
    fun `repeated pause or resume changes nothing`() {
        val paused = TimerClock(startedAt = 0).pause(10_000)
        assertEquals(paused, paused.pause(20_000))
        val running = paused.resume(30_000)
        assertEquals(running, running.resume(40_000))
    }

    @Test
    fun `the preparation warns at 3, 2 and 1 seconds`() {
        val warnings = (0L until PREP_MS step 100).mapNotNull { warningSecond(plan, workoutPosition(plan, it)) }
        assertEquals(listOf(3, 2, 1), warnings.distinct())
    }

    @Test
    fun `a normal round warns at 3, 2 and 1 seconds`() {
        assertEquals(listOf(3, 2, 1), warningsIn(round = 1))
        assertEquals(listOf(3, 2, 1), warningsIn(round = 5))
    }

    @Test
    fun `the first warning is due exactly 3 seconds before the end`() {
        assertEquals(null, warningSecond(plan, roundAt(at(1, 56_999))))
        assertEquals(3, warningSecond(plan, roundAt(at(1, 57_000))))
    }

    @Test
    fun `the last round has no warning`() {
        assertEquals(emptyList<Int>(), warningsIn(round = 6))
    }

    @Test
    fun `a finished workout has no warning`() {
        assertEquals(null, warningSecond(plan, Finished))
        assertFalse(isSpecialWarningDue(plan, Finished))
    }

    @Test
    fun `special rounds every 2 and every 3`() {
        assertEquals(listOf(2, 4, 6), (1..6).filter { isSpecialRound(it, true, 2) })
        assertEquals(listOf(3, 6), (1..6).filter { isSpecialRound(it, true, 3) })
    }

    @Test
    fun `no special rounds when switched off`() {
        assertEquals(emptyList<Int>(), (1..6).filter { isSpecialRound(it, false, 2) })
        assertEquals(emptyList<Int>(), specialWarningRounds(plan.copy(specialEnabled = false, specialEvery = 2)))
    }

    @Test
    fun `the special warning comes in the round before a special round`() {
        assertEquals(listOf(1, 3, 5), specialWarningRounds(plan.copy(specialEnabled = true, specialEvery = 2)))
        assertEquals(listOf(2, 5), specialWarningRounds(plan.copy(specialEnabled = true, specialEvery = 3)))
    }

    @Test
    fun `the special warning needs a next round`() {
        val five = WorkoutPlan(rounds = 5, roundMs = 60_000, specialEnabled = true, specialEvery = 2)
        assertEquals(listOf(1, 3), specialWarningRounds(five))
    }

    @Test
    fun `the special warning starts exactly three quarters into the round`() {
        val special = plan.copy(specialEnabled = true, specialEvery = 2)
        assertFalse(isSpecialWarningDue(special, roundAt(at(1, 44_999), special)))
        assertTrue(isSpecialWarningDue(special, roundAt(at(1, 45_000), special)))
    }

    @Test
    fun `the preparation never gives the special warning`() {
        val every = plan.copy(specialEnabled = true, specialEvery = 1)
        assertFalse(isSpecialWarningDue(every, workoutPosition(every, PREP_MS - 1)))
    }

    @Test
    fun `rounds are limited to 1 to 999`() {
        assertEquals(listOf(1, 1, 999, 999), listOf(0, 1, 999, 1_000).map(::clampRounds))
    }

    @Test
    fun `round seconds are limited to 5 to 3600`() {
        assertEquals(listOf(5, 5, 3_600, 3_600), listOf(4, 5, 3_600, 3_601).map(::clampRoundSeconds))
    }
}
