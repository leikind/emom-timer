package be.profy.emom.timer

import android.content.Context
import android.os.PowerManager

class WorkoutBackground(
    private val context: Context,
) {
    private val notification = WorkoutNotification(context)
    private val wakeLock =
        context
            .getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "emom:workout")
            .apply { setReferenceCounted(false) }

    fun start(
        prepMs: Long,
        workoutLeftMs: Long,
    ) {
        keepAwake(workoutLeftMs)
        WorkoutService.start(context, prepMs)
    }

    fun show(
        status: WorkoutStatus,
        leftMs: Long,
    ) = notification.show(status, leftMs)

    fun pause(status: WorkoutStatus) {
        letSleep()
        notification.show(status, leftMs = null)
    }

    fun resume(
        status: WorkoutStatus,
        leftMs: Long,
        workoutLeftMs: Long,
    ) {
        keepAwake(workoutLeftMs)
        notification.show(status, leftMs)
    }

    fun stop() {
        letSleep()
        WorkoutService.stop(context)
    }

    private fun keepAwake(workoutLeftMs: Long) = wakeLock.acquire(workoutLeftMs + WAKE_LOCK_MARGIN_MS)

    private fun letSleep() {
        if (wakeLock.isHeld) wakeLock.release()
    }

    companion object {
        private const val WAKE_LOCK_MARGIN_MS = 60_000L
    }
}
