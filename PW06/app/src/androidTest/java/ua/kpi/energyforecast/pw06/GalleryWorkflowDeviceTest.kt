package ua.kpi.energyforecast.pw06

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import ua.kpi.energyforecast.pw06.data.*
import ua.kpi.energyforecast.pw06.domain.EnergyReading
import ua.kpi.energyforecast.pw06.ui.*

class GalleryWorkflowDeviceTest {
    @get:Rule val ui=createComposeRule()
    @Test fun galleryRenamesFiltersSortsAndPreviewsItsImportedPhoto() = runBlocking {
        val app=InstrumentationRegistry.getInstrumentation().targetContext.applicationContext as Application
        val directory=Files.createTempDirectory(app.cacheDir.toPath(),"gallery-test-").toFile()
        val building="Gallery ${UUID.randomUUID()}"
        val store=EnergyReadingStore(File(directory,"readings.json"))
        store.save(listOf(EnergyReading(building,LocalDate.of(2026,11,1),1.0)))
        val readings=ui.runOnUiThread { ReadingsViewModel(app,store) }
        val attachments=ui.runOnUiThread { AttachmentsViewModel(app) }
        withTimeout(5_000) { readings.state.first { it.ready && !it.busy } }
        val before=withTimeout(5_000) { attachments.state.first { !it.busy } }.items.map { it.id }.toSet()
        var ownedId: String?=null
        try {
            val photo=File(directory,"fixture.png")
            val bitmap=Bitmap.createBitmap(800,400,Bitmap.Config.ARGB_8888)
            photo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG,100,it) }; bitmap.recycle()
            ui.runOnUiThread { attachments.attach(building,Uri.fromFile(photo)) }
            val added=withTimeout(5_000) { attachments.state.first { !it.busy && it.items.any { row -> row.id !in before } } }
            val imported=added.items.single { it.id !in before }
            ownedId=imported.id
            ui.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) { AttachmentsPanel(readings,attachments) } } }
            ui.onNode(hasSetTextAction() and hasText("Об’єкт споживання")).performScrollTo().performTextReplacement(building)
            androidx.test.espresso.Espresso.closeSoftKeyboard()
            // The async thumbnail inserts a 100dp image above the action buttons.
            // Wait for that layout to settle before performing coordinate clicks.
            withTimeout(10_000) {
                while(ui.onAllNodesWithContentDescription("Мініатюра: ${imported.name}").fetchSemanticsNodes().isEmpty()) delay(25)
            }
            ui.onNodeWithText("Перейменувати").performScrollTo().performClick()
            ui.onNode(hasSetTextAction() and hasText("Назва")).performTextReplacement("UI лічильник")
            ui.onNodeWithText("Зберегти").performClick()
            withTimeout(5_000) { attachments.state.first { !it.busy && it.items.any { row -> row.name=="UI лічильник" } } }
            androidx.test.espresso.Espresso.closeSoftKeyboard()
            ui.onNodeWithText("Переглянути").performScrollTo().assertIsDisplayed().performClick()
            // Yield the runBlocking event loop while IO/produceState completes;
            // a blocking waitUntil can leave the actual dialog stuck on its loader.
            withTimeout(5_000) {
                while(ui.onAllNodesWithContentDescription("Перегляд: UI лічильник").fetchSemanticsNodes().isEmpty()) delay(25)
            }
            ui.onNodeWithText("Закрити").performClick()
            ui.onNodeWithText("Сортування: найновіші").performScrollTo()
            ui.onNodeWithText("PDF",substring=false).assertIsDisplayed().performClick()
            ui.onNodeWithText("Немає вкладень за цим фільтром.").assertExists()
            ui.onNodeWithText("Усі",substring=false).performClick()
            ui.onNodeWithText("Сортування: найновіші").performScrollTo().performClick()
            ui.onNodeWithText("Сортування: за типом").assertExists()
            val persisted=AttachmentStore(File(app.filesDir,"attachments"),app.contentResolver).scan().items.first { it.id==ownedId }
            assertEquals("UI лічильник",persisted.name)
        } catch(e: Throwable) {
            runCatching {
                val roots=ui.onAllNodes(isRoot(),useUnmergedTree=true)
                File(app.filesDir,"stage3-gallery-semantics.txt").writeText(
                    roots.fetchSemanticsNodes().indices.joinToString("\n--- root ---\n") { roots[it].printToString() })
            }
            throw e
        } finally {
            ownedId?.let { File(File(app.filesDir,"attachments"),it).deleteRecursively() }
            directory.deleteRecursively()
        }
    }
}
