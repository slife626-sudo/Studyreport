package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.R

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val notifId = intent.getIntExtra(StudyReminderScheduler.EXTRA_NOTIFICATION_ID, 1001)
        val defaultTitle = if (action == StudyReminderScheduler.ACTION_EVENING) {
            context.getString(R.string.reminder_evening_title)
        } else {
            context.getString(R.string.reminder_morning_title)
        }
        val defaultBody = if (action == StudyReminderScheduler.ACTION_EVENING) {
            context.getString(R.string.reminder_evening_body)
        } else {
            context.getString(R.string.reminder_morning_body)
        }
        val title = intent.getStringExtra(StudyReminderScheduler.EXTRA_TITLE) ?: defaultTitle
        val body = intent.getStringExtra(StudyReminderScheduler.EXTRA_BODY) ?: defaultBody

        StudyReminderScheduler.sendNotification(
            context = context,
            notificationId = notifId,
            title = title,
            body = body,
        )

        // Reschedule for the next chosen day so daily habit reminders continue seamlessly
        val hour = intent.getIntExtra(StudyReminderScheduler.EXTRA_HOUR, -1)
        val minute = intent.getIntExtra(StudyReminderScheduler.EXTRA_MINUTE, -1)
        if (hour in 0..23 && minute in 0..59) {
            StudyReminderScheduler.scheduleDailyAlarm(
                context = context,
                requestCode = notifId,
                action = action,
                hour = hour,
                minute = minute,
                title = title,
                body = body,
                forceNextDay = true,
                daysOfWeek = intent.getIntArrayExtra(StudyReminderScheduler.EXTRA_DAYS)?.toList().orEmpty(),
            )
        }
    }
}
