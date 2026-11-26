package ua.kpi.geothermal.pz25

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test

class GeothermalUiTest {
    @get:Rule
    val rule = createAndroidComposeRule<MainActivity>()

    @Test
    fun clickingPeakButtonUpdatesUiState() {
        rule.onNodeWithText("Свердловина А • 29.8 МВт").assertIsDisplayed()
        rule.onNodeWithText("Піковий режим").performClick()
        rule.onNodeWithText("Свердловина Б • 56.4 МВт").assertIsDisplayed()
        rule.onNodeWithText("Оцінка: Критичне навантаження").assertIsDisplayed()
    }
}
