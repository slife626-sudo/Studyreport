package com.example

import com.example.data.NtrcaStudyPlan90
import com.example.data.PlanTaskItem
import com.example.data.allocateDailyTarget
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlanTimeAllocatorTest {
    @Test
    fun everyDayAddsUpToTheDailyTarget() {
        for (target in listOf(120, 180, 240, 360, 480)) {
            for (day in NtrcaStudyPlan90.allDays) {
                val shares = allocateDailyTarget(day.tasks, target)
                assertEquals("day ${day.dayNumber}", target, shares.sumOf { it.estimatedMinutes })
                assertTrue(shares.all { it.estimatedMinutes >= 5 })
                assertEquals(day.tasks.map { it.key }, shares.map { it.key })
            }
        }
    }

    @Test
    fun keepsEstimatesWhenTargetIsTooSmall() {
        val tasks = List(4) { PlanTaskItem(key = "t$it", subject = "s", topic = "t") }
        assertEquals(tasks, allocateDailyTarget(tasks, 15))
    }
}
