package ua.kpi.doctrack.data.remote

import java.net.URI
import java.net.URL

/** Validates the origin before any request is sent. */
internal fun serverOrigin(value: String, allowLocalHttp: Boolean): URL {
    val uri = URI.create(value.trim())
    require(
        uri.host != null && uri.userInfo == null && uri.rawQuery == null &&
            uri.rawFragment == null && uri.rawPath in listOf("", "/") &&
            (uri.port == -1 || uri.port in 1..65535)
    )
    val localDebugOrigin = allowLocalHttp && uri.scheme == "http" &&
        uri.host in setOf("127.0.0.1", "10.0.2.2")
    require(uri.scheme == "https" || localDebugOrigin)
    return uri.toURL()
}
