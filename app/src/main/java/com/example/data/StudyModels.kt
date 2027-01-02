package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TargetPriority(val labelBn: String) {
    HIGH("জরুরি"),
    MEDIUM("মাঝারি"),
    LOW("সাধারণ");

    companion object {
        fun safeValueOf(raw: String?): TargetPriority =
            entries.firstOrNull { it.name == raw } ?: MEDIUM
    }
}

enum class SessionSource(val labelBn: String) {
    TIMER("ফোকাস টাইমার"),
    ROUTINE("দৈনিক রুটিন"),
    MANUAL("ম্যানুয়াল লগ");

    companion object {
        fun safeValueOf(raw: String?): SessionSource =
            entries.firstOrNull { it.name == raw } ?: MANUAL
    }
}

/** Longest single study session that firestore.rules accepts. */
const val MAX_SESSION_MINUTES = 600

object StudyCatalog {
    val colorKeys = listOf("teal", "amber", "indigo", "coral", "sage", "plum")

    val subjects = listOf(
        SubjectMeta("বাংলা", "amber"),
        SubjectMeta("ইংরেজি", "indigo"),
        SubjectMeta("গণিত", "teal"),
        SubjectMeta("সাধারণ জ্ঞান", "sage"),
        SubjectMeta("বিজ্ঞান ও আইসিটি", "coral"),
        SubjectMeta("মানসিক দক্ষতা", "plum"),
        SubjectMeta("মডেল টেস্ট", "indigo"),
    )

    val examGoals = listOf(
        "বিসিএস (BCS)",
        "ব্যাংক জব",
        "প্রাথমিক শিক্ষক",
        "সরকারি চাকরি",
        "এনটিআরসিএ",
    )

    fun colorKeyForSubject(subject: String): String =
        subjects.firstOrNull { it.name == subject }?.colorKey ?: "teal"
}

/** One row on the timer screen: a subject with its own colour and today's total. */
@Keep
@IgnoreExtraProperties
data class SubjectTimer(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val colorKey: String = "teal",
    val position: Int = 0,
    val hidden: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

/**
 * The built-in subjects plus whatever the user saved. A built-in subject gets a document only once
 * it is changed, so new users (and anyone offline) see the full list straight away.
 */
fun mergeSubjectTimers(saved: List<SubjectTimer>): List<SubjectTimer> {
    val defaults = StudyCatalog.subjects.mapIndexed { i, subject ->
        SubjectTimer(id = "default_$i", title = subject.name, colorKey = subject.colorKey, position = i)
    }
    val savedIds = saved.map { it.id }.toSet()
    return (saved + defaults.filter { it.id !in savedIds }).sortedWith(compareBy({ it.position }, { it.id }))
}

/**
 * Moves a visible timer one place up (-1) or down (+1) past its visible neighbour.
 * Returns only the timers whose position changed.
 */
fun moveSubjectTimer(timers: List<SubjectTimer>, id: String, step: Int): List<SubjectTimer> {
    val visible = timers.filter { !it.hidden }
    val from = visible.indexOfFirst { it.id == id }
    val neighbour = visible.getOrNull(from + step)
    if (from < 0 || neighbour == null) return emptyList()
    val reordered = timers.toMutableList()
    val moved = reordered.removeAt(timers.indexOfFirst { it.id == id })
    val target = reordered.indexOfFirst { it.id == neighbour.id }
    reordered.add(if (step > 0) target + 1 else target, moved)
    return reordered.mapIndexedNotNull { i, timer -> if (timer.position == i) null else timer.copy(position = i) }
}

data class SubjectMeta(
    val name: String,
    val colorKey: String,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val examGoal: String = "বিসিএস (BCS)",
    val dailyTargetMinutes: Int = 240,
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 7,
    val reminderMinute: Int = 0,
    val eveningReminderEnabled: Boolean = true,
    val eveningReminderHour: Int = 21,
    val eveningReminderMinute: Int = 0,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudyRoutine(
    @DocumentId val id: String = "",
    val userId: String = "",
    val subject: String = "বাংলা",
    val topic: String = "",
    val startHour: Int = 7,
    val startMinute: Int = 0,
    val durationMinutes: Int = 60,
    val daysOfWeek: List<Int> = listOf(1, 2, 3, 4, 5, 6, 7),
    val reminderEnabled: Boolean = true,
    val colorKey: String = "teal",
    val active: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudyTarget(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subject: String = "বাংলা",
    val dateKey: String = "",
    val targetMinutes: Int = 45,
    val completedMinutes: Int = 0,
    val completed: Boolean = false,
    val priority: String = TargetPriority.MEDIUM.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class DailyStudyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val monthKey: String = "",
    val totalMinutes: Int = 0,
    val targetMinutes: Int = 240,
    val completedRoutineIds: List<String> = emptyList(),
    val completedTargetsCount: Int = 0,
    val totalTargetsCount: Int = 0,
    val goalMet: Boolean = false,
    val note: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class StudySession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = "",
    val monthKey: String = "",
    val subject: String = "বাংলা",
    val topic: String = "",
    val durationMinutes: Int = 30,
    val source: String = SessionSource.MANUAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}
