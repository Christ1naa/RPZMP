package ua.kpi.energyforecast.rgr.data

import org.junit.Assert.*
import org.junit.Test
import ua.kpi.energyforecast.rgr.domain.*

class ReadingFilesTest {
    private val a=EnergyReading("Будівля \"А\", Київ",readingDate("2026-11-01"),12.5)
    private val b=a.copy(date=a.date.plusDays(1),kwh=0.0)
    @Test fun csvRoundTripUnicodeQuotesCommasAndBom() {
        val text=ReadingFiles.encode(listOf(a,b),ReadingFormat.CSV)
        assertEquals(listOf(a,b),ReadingFiles.decode("\uFEFF"+text.replace("\n","\r\n")))
    }
    @Test fun jsonRoundTripPreservesValues() {
        assertEquals(listOf(a,b),ReadingFiles.decode(ReadingFiles.encode(listOf(a,b),ReadingFormat.JSON)))
    }
    @Test fun malformedDatesNumbersAndDuplicateRowsAreRejected() {
        for(row in listOf("A,2026-02-29,1","A,2026-11-01,-1","A,2026-11-01,1e309","A,2026-11-01,NaN","A,2026-11-01,1\nA,2026-11-01,1"))
            assertThrows(IllegalArgumentException::class.java){ReadingFiles.decode("building,date,kwh\n"+row)}
    }
    @Test fun schemaAndTypesAreStrict() {
        for(json in listOf("""{"version":2,"readings":[]}""","""{"version":1,"readings":[{"building":"A","date":"2026-11-01","kwh":"12"}]}""","""{"version":1,"readings":[null]}"""))
            assertThrows(IllegalArgumentException::class.java){ReadingFiles.decode(json)}
    }
    @Test fun invalidUtf8AndLargeInputAreRejected() {
        assertThrows(IllegalArgumentException::class.java){ReadingFiles.read(byteArrayOf(0xC3.toByte(),0x28).inputStream())}
        assertThrows(IllegalArgumentException::class.java){ReadingFiles.read(ByteArray(8*1024*1024+1).inputStream())}
    }
    @Test fun conflictsDoNotMutateInputAndIdenticalValuesAreIdempotent() {
        val old=listOf(a)
        assertEquals(listOf(a,b),ReadingFiles.merge(old,listOf(a,b)))
        assertThrows(IllegalArgumentException::class.java){ReadingFiles.merge(old,listOf(b,a.copy(kwh=9.0)))}
        assertEquals(listOf(a),old)
    }
    @Test fun domainRejectsInvalidIdentifiersAndValues() {
        for(value in listOf(-1.0,Double.NaN,Double.POSITIVE_INFINITY,1e13))
            assertThrows(IllegalArgumentException::class.java){a.copy(kwh=value)}
        assertThrows(IllegalArgumentException::class.java){EnergyObject(id="invalid",name="A")}
        assertThrows(IllegalArgumentException::class.java){EnergyObject(name=" A ")}
        assertThrows(IllegalArgumentException::class.java){readingDate("0000-01-01")}
    }
}
