package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val NTRCA_PLAN_ID = "ntrca_90_days"
const val NEED_PLAN_ID = "need_english_90_days"

data class PlanTaskItem(
    val key: String,
    val subject: String,
    val topic: String,
    val pages: String = "",
    val estimatedMinutes: Int = 35,
    val colorKey: String = "teal",
)

data class PlanDay(
    val dayNumber: Int,
    val title: String,
    val isRevisionDay: Boolean = false,
    val tasks: List<PlanTaskItem>,
)

@Keep
@IgnoreExtraProperties
data class StudyPlanProgress(
    @DocumentId val id: String = "",
    val userId: String = "",
    val planId: String = NTRCA_PLAN_ID,
    val active: Boolean = true,
    val startDateKey: String = "",
    val completedItemKeys: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

object NtrcaStudyPlan90 {
    val allDays: List<PlanDay> by lazy {
        NtrcaStudyPlanPart1.days + NtrcaStudyPlanPart2.days
    }

    val totalTaskCount: Int by lazy {
        allDays.sumOf { it.tasks.size }
    }

    fun getDay(dayNumber: Int): PlanDay? = allDays.firstOrNull { it.dayNumber == dayNumber }
}
