package com.example.timer

import android.content.Context
import com.example.data.MAX_SESSION_MINUTES
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

enum class TimerMode { COUNTDOWN, STOPWATCH }

data class FocusTimerState(
    val userId: String = "",
    val mode: TimerMode = TimerMode.COUNTDOWN,
    val subject: String = "",
    val colorKey: String = "teal",
    val totalSeconds: Int = 25 * 60,
    /** Wall-clock start of the current stretch, or null while stopped. */
    val startedAt: Long? = null,
    /** Time from earlier stretches, before the last pause. */
    val accumulatedMs: Long = 0L,
    /** Whether the "time is up" notification was already shown. */
    val doneNotified: Boolean = false,
) {
    val isRunning: Boolean get() = startedAt != null
    val isIdle: Boolean get() = startedAt == null && accumulatedMs == 0L

    /** When a running countdown ends; null for a stopwatch or a stopped timer. */
    val endsAt: Long?
        get() = if (mode == TimerMode.COUNTDOWN && startedAt != null) {
            startedAt + totalSeconds * 1000L - accumulatedMs
        } else {
            null
        }

    fun elapsedMs(now: Long): Long {
        val elapsed = accumulatedMs + (startedAt?.let { (now - it).coerceAtLeast(0L) } ?: 0L)
        return if (mode == TimerMode.COUNTDOWN) elapsed.coerceAtMost(totalSeconds * 1000L) else elapsed
    }

    /** Seconds shown on the clock face: time left for a countdown, time passed for a stopwatch. */
    fun displaySeconds(now: Long): Int = when (mode) {
        TimerMode.COUNTDOWN -> ((totalSeconds * 1000L - elapsedMs(now) + 999L) / 1000L).toInt()
        TimerMode.STOPWATCH -> (elapsedMs(now) / 1000L).toInt()
    }

    fun isDue(now: Long): Boolean = endsAt?.let { now >= it } ?: false
}

data class FinishedStudy(val subject: String, val minutes: Int, val endedAt: Long)

/**
 * The single focus timer. It stores timestamps on the device instead of counting, so it stays right
 * while the screen is off and survives the app being closed. [TimerAlerts] tells the user it ended.
 */
class FocusTimer internal constructor(
    private val context: Context,
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val prefs = context.getSharedPreferences("prostuti_focus_timer", Context.MODE_PRIVATE)
    private val _state = MutableStateFlow(load())
    val state: StateFlow<FocusTimerState> = _state.asStateFlow()

    /** Drops a timer left behind by another account and re-arms the alerts of a running one. */
    @Synchronized
    fun bindUser(userId: String) {
        if (_state.value.userId != userId) save(FocusTimerState(userId = userId)) else restoreAlerts()
    }

    @Synchronized
    fun configure(
        subject: String = _state.value.subject,
        colorKey: String = _state.value.colorKey,
        mode: TimerMode = _state.value.mode,
        minutes: Int = _state.value.totalSeconds / 60,
    ) {
        if (!_state.value.isIdle) return
        save(
            _state.value.copy(
                subject = subject,
                colorKey = colorKey,
                mode = mode,
                totalSeconds = minutes.coerceIn(5, 180) * 60,
            ),
        )
    }

    @Synchronized
    fun start() {
        val cur = _state.value
        if (!cur.isRunning) save(cur.copy(startedAt = now(), doneNotified = false))
    }

    @Synchronized
    fun pause() {
        val cur = _state.value
        val time = now()
        // A countdown that already ended is waiting to be logged, not paused
        if (!cur.isRunning || cur.isDue(time)) return
        save(cur.copy(startedAt = null, accumulatedMs = cur.elapsedMs(time)))
    }

    @Synchronized
    fun reset() = save(_state.value.copy(startedAt = null, accumulatedMs = 0L, doneNotified = false))

    /** Ends the timer now and returns what was studied. */
    @Synchronized
    fun finish(): FinishedStudy? {
        val cur = _state.value
        if (cur.isIdle) return null
        val time = now()
        val done = FinishedStudy(
            subject = cur.subject,
            minutes = (cur.elapsedMs(time) / 60_000L).toInt().coerceIn(1, MAX_SESSION_MINUTES),
            endedAt = cur.endsAt?.coerceAtMost(time) ?: time,
        )
        reset()
        return done
    }

    /** Returns a countdown that has run out, exactly once, so it cannot be logged twice. */
    @Synchronized
    fun takeIfDue(): FinishedStudy? {
        if (!_state.value.isDue(now())) return null
        notifyDoneOnce()
        return finish()
    }

    /** Called by the alarm and after a reboot; works without the app being open. */
    @Synchronized
    fun restoreAlerts() {
        if (_state.value.isDue(now())) notifyDoneOnce() else TimerAlerts.sync(context, _state.value, now())
    }

    @Synchronized
    fun clear() = save(FocusTimerState())

    private fun notifyDoneOnce() {
        val cur = _state.value
        if (cur.doneNotified) return
        save(cur.copy(doneNotified = true))
        TimerAlerts.showDone(context, cur)
    }

    private fun save(new: FocusTimerState) {
        prefs.edit()
            .putString("userId", new.userId)
            .putString("mode", new.mode.name)
            .putString("subject", new.subject)
            .putString("colorKey", new.colorKey)
            .putInt("totalSeconds", new.totalSeconds)
            .putLong("startedAt", new.startedAt ?: -1L)
            .putLong("accumulatedMs", new.accumulatedMs)
            .putBoolean("doneNotified", new.doneNotified)
            .apply()
        _state.value = new
        TimerAlerts.sync(context, new, now())
    }

    private fun load(): FocusTimerState {
        val default = FocusTimerState()
        return FocusTimerState(
            userId = prefs.getString("userId", null).orEmpty(),
            mode = TimerMode.entries.firstOrNull { it.name == prefs.getString("mode", null) } ?: default.mode,
            subject = prefs.getString("subject", null).orEmpty(),
            colorKey = prefs.getString("colorKey", null) ?: default.colorKey,
            totalSeconds = prefs.getInt("totalSeconds", default.totalSeconds),
            startedAt = prefs.getLong("startedAt", -1L).takeIf { it >= 0L },
            accumulatedMs = prefs.getLong("accumulatedMs", 0L),
            doneNotified = prefs.getBoolean("doneNotified", false),
        )
    }

    companion object {
        @Volatile
        private var instance: FocusTimer? = null

        fun get(context: Context): FocusTimer = instance ?: synchronized(this) {
            instance ?: FocusTimer(context.applicationContext).also { instance = it }
        }
    }
}
