package ua.kpi.doctrack

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.After
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import ua.kpi.doctrack.data.local.DocTrackDatabase
import ua.kpi.doctrack.data.local.RoomRecordRepository
import ua.kpi.doctrack.model.DocumentRecord
import ua.kpi.doctrack.model.RecordCurrency
import ua.kpi.doctrack.model.RecordType
import ua.kpi.doctrack.ui.DocTrackApp
import ua.kpi.doctrack.ui.RecordsViewModel
import ua.kpi.doctrack.ui.screens.RecordFormScreen
import ua.kpi.doctrack.ui.theme.DocTrackTheme

/** Checks user actions across Compose fields, callbacks, navigation and saved state. */
@RunWith(AndroidJUnit4::class)
class DocTrackUiTest {
    @get:Rule val compose = createComposeRule()
    private var database: DocTrackDatabase? = null
    private val viewModels = ViewModelStore()

    @After
    fun closeDatabase() {
        InstrumentationRegistry.getInstrumentation().runOnMainSync { viewModels.clear() }
        database?.close()
    }

    private fun startRecordApp(restoration: StateRestorationTester) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, DocTrackDatabase::class.java).build()
        database = db
        val factory = viewModelFactory { initializer { RecordsViewModel(RoomRecordRepository(db)) } }
        val viewModel = ViewModelProvider.create(viewModels, factory)[RecordsViewModel::class]
        restoration.setContent { DocTrackTheme { DocTrackApp(viewModel) } }
        waitForText(text(R.string.form_add_action))
    }

    private fun waitForText(label: String) {
        compose.waitUntil(5_000) {
            compose.onAllNodesWithText(label).fetchSemanticsNodes().isNotEmpty()
        }
    }

    private fun text(id: Int) =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun field(id: Int) = compose.onNode(hasSetTextAction() and hasText(text(id)))

    private fun click(id: Int) {
        compose.onNodeWithText(text(id)).performScrollTo().performClick()
    }

    @Test fun invalidFormShowsErrorsAndDoesNotSave() {
        var saved: DocumentRecord? = null
        compose.setContent {
            DocTrackTheme { RecordFormScreen(null, { saved = it }, {}) }
        }
        click(R.string.form_save)
        compose.onAllNodesWithText(text(R.string.form_error_required)).assertCountEquals(2)
        compose.runOnIdle { assertNull(saved) }
        field(R.string.form_title).performScrollTo().performTextInput("Test document")
        field(R.string.form_valid_until).performScrollTo().performTextInput("03.11.2026")
        click(R.string.form_save)
        compose.runOnIdle {
            assertEquals("Test document", saved?.title)
            assertEquals(RecordType.DOCUMENT, saved?.type)
        }
    }

    @Test fun billControlsProduceExactAmountCurrencyAndPaymentState() {
        var saved: DocumentRecord? = null
        compose.setContent {
            DocTrackTheme { RecordFormScreen(null, { saved = it }, {}) }
        }
        click(R.string.record_type_bill)
        field(R.string.form_title).performScrollTo().performTextInput("Test bill")
        field(R.string.form_pay_until).performScrollTo().performTextInput("03.11.2026")
        field(R.string.form_amount).performScrollTo().performTextInput("35,50")
        compose.onNodeWithText("UAH").performScrollTo().performClick()
        click(R.string.record_paid)
        click(R.string.form_save)
        compose.runOnIdle {
            assertEquals(3550L, saved?.amountMinor)
            assertEquals(RecordCurrency.UAH, saved?.currency)
            assertEquals(RecordType.BILL, saved?.type)
            assertTrue(saved?.isPaid == true)
        }
    }

    @Test fun discardConfirmationKeepsInputUntilConfirmed() {
        var cancelled = false
        compose.setContent {
            DocTrackTheme { RecordFormScreen(null, {}, { cancelled = true }) }
        }
        field(R.string.form_title).performScrollTo().performTextInput("Unsaved title")
        click(R.string.form_cancel)
        compose.onNodeWithText(text(R.string.form_discard_title)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.form_keep_editing)).performClick()
        field(R.string.form_title).assertTextContains("Unsaved title")
        compose.runOnIdle { assertFalse(cancelled) }
        click(R.string.form_cancel)
        compose.onNodeWithText(text(R.string.form_discard)).performClick()
        compose.runOnIdle { assertTrue(cancelled) }
    }

    @Test fun unsavedInputSurvivesStateRestoration() {
        val restoration = StateRestorationTester(compose)
        var saved: DocumentRecord? = null
        restoration.setContent {
            DocTrackTheme { RecordFormScreen(null, { saved = it }, {}) }
        }
        field(R.string.form_title).performScrollTo().performTextInput("Restored draft")
        field(R.string.form_valid_until).performScrollTo().performTextInput("03.11.2026")
        restoration.emulateSavedInstanceStateRestore()
        field(R.string.form_title).performScrollTo().assertTextContains("Restored draft")
        click(R.string.form_save)
        compose.runOnIdle { assertEquals("Restored draft", saved?.title) }
    }

    @Test fun newRecordSurvivesNavigationAndStateRestoration() {
        val restoration = StateRestorationTester(compose)
        startRecordApp(restoration)
        compose.onNodeWithText(text(R.string.nav_server)).performClick()
        compose.onNodeWithText(text(R.string.server_empty_title)).assertIsDisplayed()
        compose.onNodeWithText(text(R.string.nav_records)).performClick()
        click(R.string.form_add_action)
        field(R.string.form_title).performScrollTo().performTextInput("Saved UI record")
        field(R.string.form_valid_until).performScrollTo().performTextInput("03.11.2026")
        click(R.string.form_save)
        waitForText(text(R.string.form_add_action))
        compose.onNode(hasScrollToIndexAction())
            .performScrollToNode(hasText("Saved UI record"))
        compose.onNodeWithText("Saved UI record").performClick()
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("Saved UI record").assertIsDisplayed()
        click(R.string.form_edit_action)
        field(R.string.form_title).assertTextContains("Saved UI record")
    }

    @Test fun paidBillDisappearsFromDeadlinesAndRemainsInRecords() {
        startRecordApp(StateRestorationTester(compose))
        click(R.string.form_add_action)
        click(R.string.record_type_bill)
        field(R.string.form_title).performScrollTo().performTextInput("Shared bill")
        field(R.string.form_pay_until).performScrollTo().performTextInput("01.01.2020")
        field(R.string.form_amount).performScrollTo().performTextInput("35,50")
        click(R.string.form_save)
        waitForText(text(R.string.form_add_action))

        compose.onNodeWithText(text(R.string.nav_deadlines)).performClick()
        waitForText("Shared bill")
        compose.onNodeWithText("Shared bill").performClick()
        click(R.string.form_edit_action)
        click(R.string.record_paid)
        click(R.string.form_save)
        waitForText(text(R.string.form_edit_action))
        waitForText(text(R.string.record_paid))
        click(R.string.details_back)
        waitForText(text(R.string.deadlines_empty_title))
        compose.onNodeWithText("Shared bill").assertDoesNotExist()
        compose.onNodeWithText(text(R.string.nav_records)).performClick()
        waitForText("Shared bill")
        compose.onNodeWithText("Shared bill").assertIsDisplayed()
    }
}
