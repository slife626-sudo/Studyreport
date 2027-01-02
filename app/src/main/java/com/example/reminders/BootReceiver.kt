package com.example.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.timer.FocusTimer

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            StudyReminderScheduler.rescheduleFromPrefs(context)
            FocusTimer.get(context).restoreAlerts()
        }
    }
}
