package be.profy.emom.timer

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

class WorkoutService : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        val type =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_HEALTH
            } else {
                0
            }
        val prepMs = intent?.getLongExtra(EXTRA_PREP_MS, 0L) ?: 0L
        val notification = WorkoutNotification(this).build(WorkoutStatus.Prep, prepMs)
        ServiceCompat.startForeground(this, WorkoutNotification.ID, notification, type)
        return START_NOT_STICKY
    }

    companion object {
        private const val EXTRA_PREP_MS = "prepMs"

        fun start(
            context: Context,
            prepMs: Long,
        ) {
            val intent = Intent(context, WorkoutService::class.java).putExtra(EXTRA_PREP_MS, prepMs)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, WorkoutService::class.java))
        }
    }
}
