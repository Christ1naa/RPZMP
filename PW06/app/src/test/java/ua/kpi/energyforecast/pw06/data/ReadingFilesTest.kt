package ua.kpi.energyforecast.pw06.data

import java.io.File
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import ua.kpi.energyforecast.pw06.domain.EnergyReading
import ua.kpi.energyforecast.pw06.domain.readingDate

class ReadingFilesTest {
    @get:Rule val directory = TemporaryFolder()
    private val first = EnergyReading("Будівля \"А\", Київ", readingDate("2026-11-01"), 12.5)
    private val second = first.copy(date = readingDate("2026-11-02"), kwh = 0.0)

    @Test fun internalCsvRoundTripIsIndependentFromAuthoritativeHistory() {
        val file = File(directory.root, "history.json")
        val store = EnergyReadingStore(file)
        store.save(listOf(first, second))
        val original = file.readBytes()
        store.saveCsvSnapshot(store.load())
        val reopened = EnergyReadingStore(file)
        assertEquals(listOf(first, second), reopened.loadCsvSnapshot())
        assertArrayEquals(original, file.readBytes())
        assertEquals(store.load(), ReadingFiles.merge(store.load(), reopened.loadCsvSnapshot()))
    }

    @Test fun missingOrCorruptInternalCsvDoesNotReplaceJson() {
        val file = File(directory.root, "history.json")
        val store = EnergyReadingStore(file)
        store.save(listOf(first))
        assertThrows(java.io.IOException::class.java) { store.loadCsvSnapshot() }
        File(directory.root, "energy-readings-snapshot.csv").writeText("broken")
        assertThrows(IllegalArgumentException::class.java) { store.loadCsvSnapshot() }
        assertEquals(listOf(first), store.load())
    }

    @Test fun recoveryPreservesCorruptBytesAndRejectsAnInvalidReplacement() {
        val file = File(directory.root, "history.json")
        val broken = byteArrayOf(123, 0, 0xff.toByte())
        file.writeBytes(broken)
        val store = EnergyReadingStore(file)
        assertThrows(IllegalArgumentException::class.java) {
            store.recover("not CSV or JSON".byteInputStream())
        }
        assertArrayEquals(broken, file.readBytes())
        assertEquals(listOf(file), directory.root.listFiles()!!.toList())

        val replacement = ReadingFiles.encode(listOf(first), ReadingFormat.CSV)
        assertEquals(listOf(first), store.recover(replacement.byteInputStream()))
        assertEquals(listOf(first), store.load())
        val backup = directory.root.listFiles()!!.single { it.name.startsWith("energy-readings-corrupt-") }
        assertArrayEquals(broken, backup.readBytes())
    }

    @Test fun csvRoundTripPreservesUnicodeCommasQuotesAndCrlf() {
        val csv = ReadingFiles.encode(listOf(first, second), ReadingFormat.CSV)
        assertEquals(listOf(first, second), ReadingFiles.decode("\uFEFF" + csv.replace("\n", "\r\n")))
    }

    @Test fun jsonRoundTripPreservesNumbersAndStrings() {
        val json = ReadingFiles.encode(listOf(first, second), ReadingFormat.JSON)
        assertEquals(listOf(first, second), ReadingFiles.decode(json))
    }

    @Test fun csvRejectsBrokenRowsDatesAndDuplicateKeys() {
        val header = "building,date,kwh\n"
        for (rows in listOf("A,2026-02-29,1", "A,2026-11-01,-1", "A,2026-11-01,1e309",
            "\"A,2026-11-01,1", "A,2026-11-01,1\nA,2026-11-01,2")) {
            assertThrows(IllegalArgumentException::class.java) { ReadingFiles.decode(header + rows) }
        }
    }

    @Test fun jsonRejectsWrongVersionWrongTypeAndMalformedStructure() {
        for (json in listOf(
            """{"version":2,"readings":[]}""",
            """{"version":1,"readings":[{"building":"A","date":"2026-11-01","kwh":"12.5"}]}""",
            """{"version":1,"readings":["""
        )) {
            assertThrows(IllegalArgumentException::class.java) { ReadingFiles.decode(json) }
        }
    }

    @Test fun malformedUtf8IsRejected() {
        assertThrows(IllegalArgumentException::class.java) {
            ReadingFiles.read(byteArrayOf(0xC3.toByte(), 0x28).inputStream())
        }
    }

    @Test fun repeatImportIsIdempotentAndConflictsDoNotChangeSavedRecords() {
        val file = File(directory.root, "readings.json")
        val store = EnergyReadingStore(file)
        assertTrue(store.load().isEmpty())
        store.save(listOf(first))
        val persisted = EnergyReadingStore(file).load()
        assertEquals(listOf(first, second), ReadingFiles.merge(persisted, listOf(first, second)))
        assertThrows(IllegalArgumentException::class.java) {
            ReadingFiles.merge(persisted, listOf(second, first.copy(kwh = 17.0)))
        }
        assertEquals(listOf(first), EnergyReadingStore(file).load())
        store.save(listOf(first, second))
        assertEquals(listOf(first, second), EnergyReadingStore(file).load())
    }
}
