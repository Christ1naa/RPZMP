package ua.kpi.energyforecast.rgr

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class ApiUiTest {
    @get:Rule val ui=createAndroidComposeRule<MainActivity>()
    @Test fun userSyncActionReallyUpdatesSavedHistory() {
        ui.waitUntil(15000){ui.onAllNodesWithText("Додати об’єкт").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("Додати об’єкт").performClick()
        ui.onNodeWithText("Назва об’єкта").performTextInput("Об’єкт REST RGR")
        ui.onNodeWithText("Зберегти об’єкт").performClick()
        ui.waitUntil(10000){ui.onAllNodesWithText("Відкрити Об’єкт REST RGR").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("Закрити повідомлення").performClick()
        ui.onNodeWithText("Відкрити Об’єкт REST RGR").performScrollTo().performClick()
        ui.onNodeWithText("Показники").performClick()
        ui.onNodeWithText("Отримати демодані API").performScrollTo().performClick()
        ui.waitUntil(25000){ui.onAllNodesWithText("Демонстраційний API: додано 14 записів.").fetchSemanticsNodes().isNotEmpty()}
        ui.onNodeWithText("Закрити повідомлення").performClick()
        ui.onNodeWithText("Історія: 14 записів").performScrollTo().assertIsDisplayed()
        ui.onNodeWithText("Отримати демодані API").performScrollTo().performClick()
        ui.waitUntil(25000){ui.onAllNodesWithText("Демонстраційний API: додано 0 записів.").fetchSemanticsNodes().isNotEmpty()}
    }
}
