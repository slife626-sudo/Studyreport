package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.example.MainActivity
import com.example.R
import com.example.data.StudyRoutine
import com.example.util.DateUtils
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.util.Calendar

object StudyReminderScheduler {
    private const val TAG = "StudyReminders"
    const val CHANNEL_ID = "prostuti_study_reminders"
    const val ACTION_MORNING = "com.example.reminders.ACTION_MORNING"
    const val ACTION_EVENING = "com.example.reminders.ACTION_EVENING"
    const val ACTION_ROUTINE = "com.example.reminders.ACTION_ROUTINE"

    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_NOTIFICATION_ID = "extra_notification_id"
    const val EXTRA_HOUR = "extra_hour"
    const val EXTRA_MINUTE = "extra_minute"
    const val EXTRA_DAYS = "extra_days"

    private const val PREFS_NAME = "prostuti_reminder_prefs"
    private const val KEY_MORNING_ENABLED = "morning_enabled"
    private const val KEY_MORNING_HOUR = "morning_hour"
    private const val KEY_MORNING_MINUTE = "morning_minute"
    private const val KEY_EVENING_ENABLED = "evening_enabled"
    private const val KEY_EVENING_HOUR = "evening_hour"
    private const val KEY_EVENING_MINUTE = "evening_minute"

    private const val KEY_ROUTINE_CODES = "routine_req_codes"
    private const val KEY_ROUTINE_ALARMS = "routine_alarms"

    private const val REQ_MORNING = 1001
    private const val REQ_EVENING = 1002
    private const val NOTIF_TEST_ID = 9001

    fun ensureNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            val manager = context.getSystemService(NotificationManager::class.java)
            manager?.createNotificationChannel(channel)
        }
    }

    fun syncDailyReminders(
        context: Context,
        morningEnabled: Boolean,
        morningHour: Int,
        morningMinute: Int,
        eveningEnabled: Boolean,
        eveningHour: Int,
        eveningMinute: Int,
    ) {
        ensureNotificationChannel(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit()
            .putBoolean(KEY_MORNING_ENABLED, morningEnabled)
            .putInt(KEY_MORNING_HOUR, morningHour)
            .putInt(KEY_MORNING_MINUTE, morningMinute)
            .putBoolean(KEY_EVENING_ENABLED, eveningEnabled)
            .putInt(KEY_EVENING_HOUR, eveningHour)
            .putInt(KEY_EVENING_MINUTE, eveningMinute)
            .apply()

        if (morningEnabled) {
            scheduleDailyAlarm(
                context = context,
                requestCode = REQ_MORNING,
                action = ACTION_MORNING,
                hour = morningHour,
                minute = morningMinute,
                title = context.getString(R.string.reminder_morning_title),
                body = context.getString(R.string.reminder_morning_body),
            )
        } else {
            cancelAlarm(context, REQ_MORNING, ACTION_MORNING)
        }

        if (eveningEnabled) {
            scheduleDailyAlarm(
                context = context,
                requestCode = REQ_EVENING,
                action = ACTION_EVENING,
                hour = eveningHour,
                minute = eveningMinute,
                title = context.getString(R.string.reminder_evening_title),
                body = context.getString(R.string.reminder_evening_body),
            )
        } else {
            cancelAlarm(context, REQ_EVENING, ACTION_EVENING)
        }
    }

    fun rescheduleFromPrefs(context: Context) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val morningEnabled = prefs.getBoolean(KEY_MORNING_ENABLED, false)
        val morningHour = prefs.getInt(KEY_MORNING_HOUR, 7)
        val morningMinute = prefs.getInt(KEY_MORNING_MINUTE, 0)
        val eveningEnabled = prefs.getBoolean(KEY_EVENING_ENABLED, false)
        val eveningHour = prefs.getInt(KEY_EVENING_HOUR, 21)
        val eveningMinute = prefs.getInt(KEY_EVENING_MINUTE, 0)

        syncDailyReminders(
            context = context,
            morningEnabled = morningEnabled,
            morningHour = morningHour,
            morningMinute = morningMinute,
            eveningEnabled = eveningEnabled,
            eveningHour = eveningHour,
            eveningMinute = eveningMinute,
        )
        rescheduleRoutinesFromPrefs(context)
    }

    private fun rescheduleRoutinesFromPrefs(context: Context) {
        val saved = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_ROUTINE_ALARMS, null) ?: return
        try {
            val alarms = JSONArray(saved)
            for (i in 0 until alarms.length()) {
                val alarm = alarms.getJSONObject(i)
                val days = alarm.getJSONArray("days")
                scheduleDailyAlarm(
                    context = context,
                    requestCode = alarm.getInt("code"),
                    action = ACTION_ROUTINE,
                    hour = alarm.getInt("hour"),
                    minute = alarm.getInt("minute"),
                    title = alarm.getString("title"),
                    body = alarm.getString("body"),
                    daysOfWeek = List(days.length()) { days.getInt(it) },
                )
            }
        } catch (e: JSONException) {
            Log.w(TAG, "Could not restore routine reminders", e)
        }
    }

    /** Schedules the next alarm. [daysOfWeek] uses 1 for Monday to 7 for Sunday; empty means every day. */
    fun scheduleDailyAlarm(
        context: Context,
        requestCode: Int,
        action: String,
        hour: Int,
        minute: Int,
        title: String,
        body: String,
        forceNextDay: Boolean = false,
        daysOfWeek: List<Int> = emptyList(),
    ) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            this.action = action
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_BODY, body)
            putExtra(EXTRA_NOTIFICATION_ID, requestCode)
            putExtra(EXTRA_HOUR, hour)
            putExtra(EXTRA_MINUTE, minute)
            putExtra(EXTRA_DAYS, daysOfWeek.toIntArray())
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val calendar = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour.coerceIn(0, 23))
            set(Calendar.MINUTE, minute.coerceIn(0, 59))
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || timeInMillis <= System.currentTimeMillis()) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
            if (daysOfWeek.any { it in 1..7 }) {
                while (DateUtils.dayOfWeekMonToSun(this) !in daysOfWeek) add(Calendar.DAY_OF_YEAR, 1)
            }
        }
        try {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                calendar.timeInMillis,
                pendingIntent,
            )
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, calendar.timeInMillis, pendingIntent)
        }
    }

    fun syncRoutineReminders(
        context: Context,
        routines: List<StudyRoutine>,
    ) {
        ensureNotificationChannel(context)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val previousCodes = prefs.getStringSet(KEY_ROUTINE_CODES, emptySet())
            ?.mapNotNull { it.toIntOrNull() } ?: emptyList()
        previousCodes.forEach { code -> cancelAlarm(context, code, ACTION_ROUTINE) }

        val activeCodes = mutableSetOf<Int>()
        val savedAlarms = JSONArray()
        routines.filter { it.active && it.reminderEnabled }.forEach { routine ->
            var reqCode = 2000 + (routine.id.hashCode() and 0x0FFF)
            // Two routines sharing a code would replace each other's alarm
            while (!activeCodes.add(reqCode)) reqCode++
            val title = "পড়ার রুটিন: ${routine.subject}"
            val body = "${routine.topic} — সময় ${DateUtils.formatDurationBn(routine.durationMinutes)}। শুরু করা যাক!"
            scheduleDailyAlarm(
                context = context,
                requestCode = reqCode,
                action = ACTION_ROUTINE,
                hour = routine.startHour,
                minute = routine.startMinute,
                title = title,
                body = body,
                daysOfWeek = routine.daysOfWeek,
            )
            savedAlarms.put(
                JSONObject()
                    .put("code", reqCode)
                    .put("hour", routine.startHour)
                    .put("minute", routine.startMinute)
                    .put("days", JSONArray(routine.daysOfWeek))
                    .put("title", title)
                    .put("body", body),
            )
        }
        // Alarms are lost on reboot; BootReceiver restores them from this copy
        prefs.edit()
            .putStringSet(KEY_ROUTINE_CODES, activeCodes.map { it.toString() }.toSet())
            .putString(KEY_ROUTINE_ALARMS, savedAlarms.toString())
            .apply()
    }

    fun cancelAllReminders(context: Context) {
        cancelAlarm(context, REQ_MORNING, ACTION_MORNING)
        cancelAlarm(context, REQ_EVENING, ACTION_EVENING)
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.getStringSet(KEY_ROUTINE_CODES, emptySet())
            ?.mapNotNull { it.toIntOrNull() }
            ?.forEach { code -> cancelAlarm(context, code, ACTION_ROUTINE) }
        prefs.edit().clear().apply()
    }

    private fun cancelAlarm(context: Context, requestCode: Int, action: String) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, StudyReminderReceiver::class.java).apply {
            this.action = action
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun sendNotification(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
    ): Boolean {
        ensureNotificationChannel(context)
        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun sendTestNotification(context: Context): Boolean = sendNotification(
        context = context,
        notificationId = NOTIF_TEST_ID,
        title = context.getString(R.string.reminder_test_title),
        body = context.getString(R.string.reminder_test_body),
    )
}
