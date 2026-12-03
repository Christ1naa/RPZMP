package ua.kpi.doctrack.data.remote

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class ServerAddressTest {
    @Test
    fun acceptsHttpsAndDebugLoopback() {
        assertEquals("example.org", serverOrigin(" https://example.org/ ", false).host)
        assertEquals(8000, serverOrigin("http://127.0.0.1:8000", true).port)
        assertEquals("10.0.2.2", serverOrigin("http://10.0.2.2:8000", true).host)
    }

    @Test
    fun rejectsCredentialsPathsAndInsecureRemoteOrigins() {
        for (origin in listOf(
            "http://127.0.0.1:8000", "http://example.org", "https://a@example.org",
            "https://example.org/api", "https://example.org?x=y", "https://example.org/#x",
            "https://example.org:0", "https://example.org:65536", "ftp://example.org"
        )) {
            assertThrows(origin, IllegalArgumentException::class.java) { serverOrigin(origin, false) }
        }
        assertThrows(IllegalArgumentException::class.java) { serverOrigin("http://example.org", true) }
    }
}
