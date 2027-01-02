package com.example

import android.app.AlarmManager
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.SubjectTimer
import com.example.data.mergeSubjectTimers
import com.example.data.moveSubjectTimer
import com.example.timer.FocusTimer
import com.example.timer.TimerMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val MINUTE = 60_000L

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FocusTimerTest {
    private val context = ApplicationProvider.getApplicationContext<Application>()
    private val alarms get() = shadowOf(context.getSystemService(AlarmManager::class.java)).scheduledAlarms
    private val shown
        get() = shadowOf(context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager)
            .allNotifications.map { it.channelId }
    private val start = System.currentTimeMillis()
    private var now = start

    private fun timer() = FocusTimer(context) { now }

    @Before
    fun allowNotifications() {
        shadowOf(context).grantPermissions(android.Manifest.permission.POST_NOTIFICATIONS)
    }

    @Test
    fun countdownSkipsPausedTimeAndMovesItsAlarm() {
        val timer = timer()
        timer.configure(subject = "গণিত", minutes = 25)
        timer.start()
        assertEquals(listOf(start + 25 * MINUTE), alarms.map { it.triggerAtMs })
        assertEquals(listOf("prostuti_timer_running"), shown)

        now += 10 * MINUTE
        timer.pause()
        assertTrue(alarms.isEmpty())
        assertTrue(shown.isEmpty())

        now += 60 * MINUTE
        assertEquals(15 * 60, timer.state.value.displaySeconds(now))
        timer.start()
        assertEquals(listOf(now + 15 * MINUTE), alarms.map { it.triggerAtMs })
    }

    @Test
    fun countdownThatEndsWhileAppIsClosedIsAnnouncedAndLoggedOnce() {
        timer().apply { bindUser("me"); configure(subject = "বাংলা", minutes = 45); start() }

        now += 45 * MINUTE
        timer().restoreAlerts() // what the alarm does, in a fresh process
        assertEquals(listOf("prostuti_timer_done"), shown)
        context.getSystemService(NotificationManager::class.java).cancelAll()

        now += 8 * 60 * MINUTE
        val reopened = timer().apply { bindUser("me") }
        val done = reopened.takeIfDue()!!
        assertEquals("বাংলা", done.subject)
        assertEquals(45, done.minutes)
        assertEquals(start + 45 * MINUTE, done.endedAt)
        assertTrue("must not ring again", shown.isEmpty())
        assertNull(reopened.takeIfDue())
        assertNull(timer().takeIfDue())
    }

    @Test
    fun stopwatchCountsUpAndStaysWithinTheLogLimit() {
        val timer = timer()
        timer.configure(subject = "English", mode = TimerMode.STOPWATCH)
        timer.start()
        now += 90 * MINUTE
        assertEquals(90 * 60, timer.state.value.displaySeconds(now))
        assertTrue(alarms.isEmpty())
        now += 20 * 60 * MINUTE
        assertEquals(600, timer.finish()!!.minutes)
        assertTrue(timer.state.value.isIdle)
    }

    @Test
    fun runningTimerCannotBeReconfiguredAndIsDroppedForAnotherUser() {
        val timer = timer().apply { bindUser("me"); configure(subject = "বাংলা"); start() }
        timer.configure(subject = "গণিত")
        assertEquals("বাংলা", timer.state.value.subject)
        timer.bindUser("someone else")
        assertTrue(timer.state.value.isIdle)
        assertTrue(alarms.isEmpty())
    }

    @Test
    fun savedTimersReplaceDefaultsAndMovingSkipsHiddenOnes() {
        val merged = mergeSubjectTimers(
            listOf(
                SubjectTimer(id = "default_1", title = "ইংরেজি", position = 1, hidden = true),
                SubjectTimer(id = "mine", title = "আইন", position = 7),
            ),
        )
        assertEquals(8, merged.size)
        assertEquals("mine", merged.last().id)

        val changed = moveSubjectTimer(merged, "default_2", -1).associateBy { it.id }
        val after = merged.map { changed[it.id] ?: it }.sortedBy { it.position }.filter { !it.hidden }
        assertEquals(listOf("default_2", "default_0", "default_3"), after.take(3).map { it.id })
        assertTrue(moveSubjectTimer(merged, "default_0", -1).isEmpty())
        assertFalse(moveSubjectTimer(merged, "mine", -1).isEmpty())
    }
}
