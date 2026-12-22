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

object StudyCatalog {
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
