package cz.utb.ap7mt.counter

import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import cz.utb.ap7mt.counter.ui.holidays.*
import org.junit.Rule
import org.junit.Test
import org.junit.Assert.*
import java.time.LocalDate

class HolidayScreenTest {
    @get:Rule val compose = createComposeRule()

    @Test fun showsCountdownAndForwardsSelection() {
        val today = LocalDate.parse("2026-10-15")
        var selected: String? = null
        compose.setContent {
            MaterialTheme {
                HolidayScreen(HolidayUiState(today = today, holidays = listOf(
                    Holiday("one", "První", today.plusDays(1)), Holiday("two", "Druhý", today.plusDays(3)),
                ), loading = false), { selected = it }, {})
            }
        }
        compose.onNodeWithText("Zbývá dnů: 1").assertIsDisplayed()
        compose.onNodeWithText("18. 10. 2026 – Druhý").performScrollTo().performClick()
        compose.runOnIdle { assertEquals("two", selected) }
    }
}
