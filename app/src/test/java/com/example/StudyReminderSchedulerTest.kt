package com.example

import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import androidx.test.core.app.ApplicationProvider
import com.example.data.StudyRoutine
import com.example.reminders.BootReceiver
import com.example.reminders.StudyReminderScheduler
import com.example.util.DateUtils
import java.util.Calendar
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class StudyReminderSchedulerTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val alarmManager = context.getSystemService(AlarmManager::class.java)

    private fun alarmDays(): List<Int> = shadowOf(alarmManager).scheduledAlarms.map { alarm ->
        DateUtils.dayOfWeekMonToSun(Calendar.getInstance().apply { timeInMillis = alarm.triggerAtMs })
    }

    @Test
    fun routineAlarmFallsOnItsChosenDay() {
        for (day in 1..7) {
            StudyReminderScheduler.syncRoutineReminders(
                context,
                listOf(StudyRoutine(id = "r", daysOfWeek = listOf(day))),
            )
            assertEquals(listOf(day), alarmDays())
            assertTrue(shadowOf(alarmManager).scheduledAlarms.all { it.triggerAtMs > System.currentTimeMillis() })
        }
    }

    @Test
    fun everyRoutineGetsAnAlarmEvenWhenIdsCollide() {
        // "Aa" and "BB" have the same hash code
        val routines = List(20) { StudyRoutine(id = "routine$it") } + StudyRoutine(id = "Aa") + StudyRoutine(id = "BB")
        StudyReminderScheduler.syncRoutineReminders(context, routines)
        assertEquals(22, shadowOf(alarmManager).scheduledAlarms.size)
    }

    @Test
    fun rebootRestoresRoutineAlarms() {
        StudyReminderScheduler.syncRoutineReminders(context, listOf(StudyRoutine(id = "r", daysOfWeek = listOf(5))))
        shadowOf(alarmManager).scheduledAlarms.toList().forEach { alarmManager.cancel(it.operation!!) }
        assertTrue(alarmDays().isEmpty())

        BootReceiver().onReceive(context, Intent(Intent.ACTION_BOOT_COMPLETED))
        assertEquals(listOf(5), alarmDays())
    }
}
