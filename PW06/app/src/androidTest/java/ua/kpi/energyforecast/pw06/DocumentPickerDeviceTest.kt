package ua.kpi.energyforecast.pw06

import android.app.Application
import android.content.ContentValues
import android.os.Environment
import android.provider.MediaStore
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.filters.SdkSuppress
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.uiautomator.*
import java.io.File
import java.nio.file.Files
import java.util.UUID
import java.util.regex.Pattern
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import ua.kpi.energyforecast.pw06.data.*
import ua.kpi.energyforecast.pw06.ui.*

/** Exercises actual Android OpenDocument/CreateDocument, not just file:// resolver fixtures. */
@SdkSuppress(minSdkVersion=29)
class DocumentPickerDeviceTest {
    @get:Rule val ui=createComposeRule()
    private val instrumentation get()=InstrumentationRegistry.getInstrumentation()
    private val app get()=instrumentation.targetContext.applicationContext as Application
    private val device get()=UiDevice.getInstance(instrumentation)

    private fun clickStable(selector: BySelector) {
        repeat(5) {
            val node=device.wait(Until.findObject(selector),5_000) ?: throw AssertionError("Missing system picker control: $selector")
            try { node.click(); return } catch (_: StaleObjectException) { device.waitForIdle(500) }
        }
        throw AssertionError("System picker control stayed stale: $selector")
    }

    private fun downloads() {
        assertTrue("System DocumentsUI did not open",device.wait(Until.hasObject(By.pkg(Pattern.compile(".*documentsui"))),10_000))
        val roots=device.findObject(By.desc(Pattern.compile("(?i)(show roots|open navigation drawer|показати.*|відкрити.*)")))
        roots?.click()
        device.waitForIdle(1_000)
        clickStable(By.text(Pattern.compile("(?i)(downloads|завантаження)")))
    }

    @Test fun csvAndJsonPassThroughTheSystemDocumentPickerAndExport() = runBlocking {
        val directory=Files.createTempDirectory(app.cacheDir.toPath(),"saf-test-").toFile()
        val fixtures=mutableListOf<android.net.Uri>()
        val model=ui.runOnUiThread { ReadingsViewModel(app,EnergyReadingStore(File(directory,"history.json"))) }
        withTimeout(5_000) { model.state.first { it.ready && !it.busy } }
        val token="pw06-stage3-${UUID.randomUUID()}"
        try {
            ui.setContent { MaterialTheme { Column(Modifier.verticalScroll(rememberScrollState())) { ReadingsPanel(model) } } }
            for(format in ReadingFormat.entries) {
                val extension=format.name.lowercase()
                val name="$token-input.$extension"
                val value=if(format==ReadingFormat.CSV) "building,date,kwh\nSAF object,2026-11-20,12.5"
                    else """{"version":1,"readings":[{"building":"SAF object","date":"2026-11-20","kwh":12.5}]}"""
                val metadata=ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME,name)
                    put(MediaStore.Downloads.MIME_TYPE,if(format==ReadingFormat.CSV) "text/csv" else "application/json")
                    put(MediaStore.Downloads.RELATIVE_PATH,Environment.DIRECTORY_DOWNLOADS)
                }
                val uri=app.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI,metadata)!!
                fixtures+=uri
                app.contentResolver.openOutputStream(uri)!!.bufferedWriter().use { it.write(value) }
                ui.onNodeWithText("Імпортувати CSV або JSON").performScrollTo().performClick()
                downloads()
                val chosen=device.wait(Until.findObject(By.text(name)),10_000)
                assertNotNull("System picker must expose our new download $name",chosen)
                clickStable(By.text(name))
                withTimeout(10_000) { model.state.first { !it.busy && it.all.size==1 && it.notice?.startsWith("Додано записів:")==true } }
                // The export row scrolls horizontally. Scroll its vertical section first,
                // then require a visible control instead of clicking a clipped coordinate.
                ui.onNodeWithText("Добове споживання").performScrollTo()
                ui.onNode(hasClickAction() and hasText("Зберегти ${format.name}")).assertIsDisplayed().performClick()
                downloads()
                val exported="$token-export.$extension"
                val filename=device.wait(Until.findObject(By.clazz("android.widget.EditText").pkg(Pattern.compile(".*documentsui"))),5_000)!!
                filename.text=exported
                device.wait(Until.findObject(By.text(Pattern.compile("(?i)(save|зберегти)"))),5_000)!!.click()
                withTimeout(10_000) { model.state.first { !it.busy && it.notice?.startsWith("Експортовано") == true } }
                val text=device.executeShellCommand("cat /sdcard/Download/$exported")
                assertEquals(model.state.value.all,ReadingFiles.decode(text))
                // Export files remain as evidence; never delete existing downloads.
            }
        } catch(e: Throwable) {
            device.dumpWindowHierarchy(File(app.filesDir,"stage3-saf-hierarchy.xml"))
            throw e
        } finally {
            if(device.currentPackageName?.endsWith("documentsui")==true) device.pressBack()
            fixtures.forEach { app.contentResolver.delete(it,null,null) } // Only URIs created by this test.
            directory.deleteRecursively()
        }
    }
}
