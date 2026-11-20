package ua.kpi.energyforecast.pw06.data

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import ua.kpi.energyforecast.pw06.domain.ResourceSample

@OptIn(ExperimentalCoroutinesApi::class)
class ResourceHistoryTest {
    @Test fun collectorsShareOneSamplerAndLastUnsubscribeResetsHistory() = runTest {
        var starts = 0
        var stops = 0
        val history = flow {
            starts++
            try {
                emit(ResourceSample(starts.toLong(), null, null, null))
                awaitCancellation()
            } finally {
                stops++
            }
        }.shareResourceHistory(backgroundScope)

        runCurrent()
        assertEquals(0, starts)
        val first = launch { history.collect() }
        val second = launch { history.collect() }
        runCurrent()
        assertEquals(1, starts)
        assertEquals(1L, history.value.single().uptimeMs)
        first.cancelAndJoin()
        runCurrent()
        assertEquals(0, stops)
        second.cancelAndJoin()
        runCurrent()
        assertEquals(1, stops)
        assertTrue(history.value.isEmpty())

        val reopened = launch { history.collect() }
        runCurrent()
        assertEquals(2L, history.value.single().uptimeMs)
        reopened.cancelAndJoin()
        runCurrent()
        assertEquals(2, stops)
    }
}
