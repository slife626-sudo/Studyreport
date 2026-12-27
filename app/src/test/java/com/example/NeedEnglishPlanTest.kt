package com.example

import com.example.data.NeedEnglishPlan90
import com.example.data.NtrcaStudyPlan90
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NeedEnglishPlanTest {
    private val tasks = NeedEnglishPlan90.allDays.flatMap { it.tasks }

    @Test
    fun coversNinetyDaysOfOneHourEach() {
        assertEquals((1..90).toList(), NeedEnglishPlan90.allDays.map { it.dayNumber })
        assertTrue(NeedEnglishPlan90.allDays.all { day -> day.tasks.sumOf { it.estimatedMinutes } == 60 })
    }

    @Test
    fun keysAreUniqueAndSeparateFromTheMainPlan() {
        val keys = tasks.map { it.key }
        val mainKeys = NtrcaStudyPlan90.allDays.flatMap { it.tasks }.map { it.key }.toSet()
        assertEquals(keys.size, keys.toSet().size)
        assertTrue(keys.none { it in mainKeys })
        // firestore.rules allows at most 500 completed keys per plan
        assertTrue(keys.size <= 500)
    }

    @Test
    fun topicsFitTheSessionLimitWithoutBeingCut() {
        // Sessions store the topic with its pages, limited to 120 characters by firestore.rules
        assertTrue(tasks.all { "${it.topic} (পৃ. ${it.pages})".length <= 120 })
    }
}
