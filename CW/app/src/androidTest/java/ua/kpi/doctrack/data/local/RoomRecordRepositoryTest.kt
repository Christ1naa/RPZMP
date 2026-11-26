package ua.kpi.doctrack.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.time.LocalDate
import java.util.UUID
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import ua.kpi.doctrack.model.DocumentRecord
import ua.kpi.doctrack.model.RecordCurrency
import ua.kpi.doctrack.model.RecordType

@RunWith(AndroidJUnit4::class)
class RoomRecordRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun storesEditsAndPaymentAcrossDatabaseReopensWithoutReseeding() = runBlocking<Unit> {
        val databaseName = "records-test-${UUID.randomUUID()}.db"
        val record = DocumentRecord(
            id = "user-bill",
            title = "Тестовий рахунок",
            type = RecordType.BILL,
            deadline = LocalDate.of(2026, 12, 13),
            issuer = "Тестова компанія",
            issuedOn = LocalDate.of(2026, 11, 26),
            amountMinor = Long.MAX_VALUE,
            currency = RecordCurrency.UAH,
            note = "Примітка",
            imagePath = "bill.jpg",
            recognizedText = "Рахунок №42"
        )
        val updated = record.copy(title = "Оновлений рахунок", isPaid = true)
        try {
            withTimeout(10_000) {
                withRepository(databaseName) { repository ->
                    assertEquals(3, repository.observeRecords().first().size)
                    repository.create(record)
                    repository.create(record)
                    assertEquals(4, repository.observeRecords().first().size)
                }

                withRepository(databaseName) { repository ->
                    val records = repository.observeRecords().first()
                    assertEquals(record, records.single { it.id == record.id })
                    assertEquals(4, records.size)
                    repository.update(updated)
                    val demo = records.single { it.id == "demo-bill-1" }
                    repository.update(demo.copy(title = "Edited demo"))
                }

                withRepository(databaseName) { repository ->
                    val reopened = repository.observeRecords().first()
                    assertEquals(4, reopened.size)
                    assertEquals(updated, reopened.single { it.id == record.id })
                    assertEquals("Edited demo", reopened.single { it.id == "demo-bill-1" }.title)
                    val badEdit = runCatching { repository.update(updated.copy(id = "missing")) }
                    assertTrue(badEdit.exceptionOrNull() is IllegalStateException)
                    val badCreate = runCatching { repository.create(record.copy(title = "")) }
                    assertTrue(badCreate.exceptionOrNull() is IllegalArgumentException)
                    assertEquals(reopened, repository.observeRecords().first())
                }
            }
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    private suspend fun withRepository(
        databaseName: String,
        block: suspend (RoomRecordRepository) -> Unit
    ) {
        val database = DocTrackDatabase.open(context, databaseName)
        try {
            block(RoomRecordRepository(database))
        } finally {
            database.close()
        }
    }
}
