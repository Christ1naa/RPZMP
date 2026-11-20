package ua.kpi.energyforecast.pw06

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test

class ResourcesUiDeviceTest {
    @get:Rule val ui = createAndroidComposeRule<MainActivity>()

    @Test fun selectedThemeSurvivesActivityRecreation() {
        val preferences = ui.activity.getSharedPreferences("appearance", 0)
        val original = preferences.getString("theme", null)
        try {
            ui.onNode(hasClickAction() and hasText("Ресурси пристрою")).performScrollTo().performClick()
            ui.onNodeWithText("Темна").performScrollTo().performClick().assertIsSelected()
            ui.activityRule.scenario.recreate()
            ui.onNodeWithText("Темна").performScrollTo().assertIsSelected()
            ui.onNodeWithText("CPU застосунку").performScrollTo().assertIsDisplayed()
        } finally {
            preferences.edit().putString("theme", original).commit()
        }
    }
}
