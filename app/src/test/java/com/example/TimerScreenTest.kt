package com.example

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Surface
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.example.data.SubjectTimer
import com.example.data.UiState
import com.example.data.mergeSubjectTimers
import com.example.timer.FocusTimerState
import com.example.ui.components.FocusTimerContent
import com.example.ui.screens.TimerScreen
import com.example.ui.theme.ProstutiTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w360dp-h780dp-xhdpi")
class TimerScreenTest {
    @get:Rule
    val compose = createComposeRule()

    private val paused = FocusTimerState(subject = "গণিত", accumulatedMs = 10 * 60_000L)

    @Test
    fun listOpensASubjectAndHidesItFromTheMenu() {
        val events = mutableListOf<String>()
        compose.setContent {
            ProstutiTheme {
                Surface {
                    TimerScreen(
                        timersState = UiState.Success(
                            mergeSubjectTimers(listOf(SubjectTimer(id = "mine", title = "আইন", colorKey = "plum", position = 7))),
                        ),
                        timerState = paused,
                        subjectMinutes = mapOf("বাংলা" to 75),
                        onOpen = { events += "open ${it.title}" },
                        onResumeActive = { events += "resume" },
                        onEdit = {},
                        onMove = { _, _ -> },
                        onSetHidden = { timer, hidden -> events += "hide ${timer.title} $hidden" },
                    )
                }
            }
        }
        compose.onNodeWithText("আজ ১ ঘণ্টা ১৫ মি.").assertExists()
        compose.onNodeWithText("১৫:০০").assertExists()
        compose.onNodeWithText("বাংলা").performClick()
        compose.onNodeWithContentDescription("ইংরেজি টাইমারের মেনু").performClick()
        compose.onNodeWithText("লুকান").performClick()
        assertEquals(listOf("open বাংলা", "hide ইংরেজি true"), events)
    }

    @Test
    fun pausedTimerOffersToLogTheElapsedTime() {
        var finished = false
        compose.setContent {
            ProstutiTheme {
                Surface { Column { FocusTimerContent(paused, { _, _ -> }, {}, {}, { finished = true }) } }
            }
        }
        compose.onNodeWithText("১০ মিনিট লগ করে শেষ করুন").performClick()
        assertEquals(true, finished)
    }
}
