package com.example.timer

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.util.DateUtils

/** The running clock in the notification shade, and the alarm and notification when time is up. */
internal object TimerAlerts {
    const val CHANNEL_RUNNING = "prostuti_timer_running"
    const val CHANNEL_DONE = "prostuti_timer_done"
    const val ID_RUNNING = 9101
    const val ID_DONE = 9102

    fun sync(context: Context, state: FocusTimerState, now: Long) {
        val alarmManager = context.getSystemService(AlarmManager::class.java)
        val alarm = alarmIntent(context)
        val endsAt = state.endsAt?.takeIf { it > now }
        if (endsAt == null) {
            alarmManager?.cancel(alarm)
        } else if (alarmManager != null) {
            val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
            if (exactAllowed) {
                alarmManager.setAlarmClock(AlarmManager.AlarmClockInfo(endsAt, openApp(context)), alarm)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endsAt, alarm)
            }
        }

        if (!state.isRunning || state.isDue(now)) {
            NotificationManagerCompat.from(context).cancel(ID_RUNNING)
            return
        }
        NotificationManagerCompat.from(context).cancel(ID_DONE)
        ensureChannels(context)
        // Android draws the ticking clock itself, so nothing has to run in the background
        val running = NotificationCompat.Builder(context, CHANNEL_RUNNING)
            .setSmallIcon(R.drawable.ic_stat_timer)
            .setContentTitle(context.getString(R.string.timer_running_title, state.subject))
            .setContentText(context.getString(R.string.timer_running_body))
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setOngoing(true)
            .setSilent(true)
            .setShowWhen(true)
            .setUsesChronometer(true)
            .setContentIntent(openApp(context))
        if (endsAt != null) {
            running.setWhen(endsAt).setChronometerCountDown(true).setTimeoutAfter(endsAt - now)
        } else {
            running.setWhen(now - state.elapsedMs(now))
        }
        post(context, ID_RUNNING, running.build())
    }

    fun showDone(context: Context, state: FocusTimerState) {
        ensureChannels(context)
        val minutes = DateUtils.formatDurationBn(state.totalSeconds / 60)
        post(
            context,
            ID_DONE,
            NotificationCompat.Builder(context, CHANNEL_DONE)
                .setSmallIcon(R.drawable.ic_stat_timer)
                .setContentTitle(context.getString(R.string.timer_done_title))
                .setContentText(context.getString(R.string.timer_done_body, state.subject, minutes))
                .setCategory(NotificationCompat.CATEGORY_ALARM)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setAutoCancel(true)
                .setContentIntent(openApp(context))
                .build(),
        )
    }

    private fun post(context: Context, id: Int, notification: Notification) {
        try {
            NotificationManagerCompat.from(context).notify(id, notification)
        } catch (_: SecurityException) {
            // The user has not allowed notifications; the timer itself still works
        }
    }

    private fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = context.getSystemService(NotificationManager::class.java) ?: return
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_RUNNING,
                context.getString(R.string.timer_channel_running),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_DONE,
                context.getString(R.string.timer_channel_done),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply { enableVibration(true) },
        )
    }

    private fun alarmIntent(context: Context): PendingIntent = PendingIntent.getBroadcast(
        context,
        0,
        Intent(context, TimerAlarmReceiver::class.java),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    private fun openApp(context: Context): PendingIntent = PendingIntent.getActivity(
        context,
        ID_RUNNING,
        Intent(context, MainActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

class TimerAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        FocusTimer.get(context).restoreAlerts()
    }
}
