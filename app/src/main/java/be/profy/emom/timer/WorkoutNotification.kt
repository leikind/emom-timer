package be.profy.emom.timer

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationCompat
import be.profy.emom.R

sealed interface WorkoutStatus {
    data object Prep : WorkoutStatus

    data class Round(
        val number: Int,
        val total: Int,
    ) : WorkoutStatus
}

class WorkoutNotification(
    private val context: Context,
) {
    private val manager = context.getSystemService(NotificationManager::class.java)

    fun show(
        status: WorkoutStatus,
        leftMs: Long?,
    ) = manager.notify(ID, build(status, leftMs))

    fun build(
        status: WorkoutStatus,
        leftMs: Long?,
    ): Notification {
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.notification_channel),
                NotificationManager.IMPORTANCE_LOW,
            ).apply { setShowBadge(false) },
        )
        val title =
            when (status) {
                WorkoutStatus.Prep -> {
                    context.getString(R.string.get_ready)
                }

                is WorkoutStatus.Round -> {
                    context.getString(
                        R.string.notification_round,
                        status.number.toString(),
                        status.total.toString(),
                    )
                }
            }
        val open = context.packageManager.getLaunchIntentForPackage(context.packageName)!!
        val builder =
            NotificationCompat
                .Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setCategory(NotificationCompat.CATEGORY_WORKOUT)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setContentIntent(
                    PendingIntent.getActivity(context, 0, open, PendingIntent.FLAG_IMMUTABLE),
                )
        if (leftMs == null) {
            builder.setContentText(context.getString(R.string.paused)).setShowWhen(false)
        } else {
            builder
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setShowWhen(true)
                .setWhen(System.currentTimeMillis() + leftMs)
        }
        return builder.build()
    }

    companion object {
        const val ID = 1
        private const val CHANNEL = "workout"
    }
}
