package ua.kpi.energyforecast.pw06

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import org.junit.Rule
import org.junit.Test
import ua.kpi.energyforecast.pw06.ui.ResourceHistory

class ResourceHistorySelectionDeviceTest {
    @get:Rule val ui = createComposeRule()

    @Test fun constantValuesUseCurrentSampleIdentitiesWhenTheWindowSlides() {
        val times = mutableStateOf(listOf(100L,200L,300L))
        ui.setContent { MaterialTheme { Column { ResourceHistory(listOf(10f,10f,10f),times.value,"CPU") } } }
        val graph = ui.onNodeWithContentDescription("CPU, графік",substring=true)
        graph.performTouchInput { click(center) }
        ui.onNodeWithText("CPU · замір 2: 10%").assertExists()
        ui.runOnIdle { times.value=listOf(200L,300L,400L) }
        ui.onNodeWithText("CPU · замір 1: 10%").assertExists()
        graph.performTouchInput { click(Offset(width-2f,height/2f)) }
        ui.onNodeWithText("CPU · замір 3: 10%").assertExists()
        ui.runOnIdle { times.value=listOf(500L,600L,700L) }
        ui.onNodeWithText("Натисніть на графік, щоб переглянути окремий замір.").assertExists()
    }
}
