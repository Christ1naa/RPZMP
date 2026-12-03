package ua.kpi.doctrack.data.remote

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import ua.kpi.doctrack.model.DocumentRecord
import ua.kpi.doctrack.model.RecordCurrency
import ua.kpi.doctrack.model.RecordType
import ua.kpi.doctrack.model.RecordValidator

internal class ServerHttpException(val status: Int) : IOException("HTTP $status")

internal class DocTrackApi(private val origin: URL) {
    suspend fun checkHealth() {
        val response = request("/health")
        if (response.get("status") != "ok") throw JSONException("Invalid health response")
    }

    suspend fun send(record: DocumentRecord): DocumentRecord =
        readRecord(record.id, request(recordPath(record.id), record.toServerJson()))

    suspend fun load(id: String): DocumentRecord = readRecord(id, request(recordPath(id)))

    private fun recordPath(id: String): String {
        require(id.matches(Regex("[A-Za-z0-9_-]{1,64}")))
        return "/api/v1/records/$id"
    }

    private suspend fun request(path: String, body: JSONObject? = null): JSONObject =
        withContext(Dispatchers.IO) {
            val connection = URL(origin, path).openConnection() as HttpURLConnection
            try {
                connection.instanceFollowRedirects = false
                connection.useCaches = false
                connection.connectTimeout = 5_000
                connection.readTimeout = 5_000
                connection.setRequestProperty("Accept", "application/json")
                if (body != null) {
                    val bytes = body.toString().toByteArray(Charsets.UTF_8)
                    connection.requestMethod = "PUT"
                    connection.doOutput = true
                    connection.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                    connection.setFixedLengthStreamingMode(bytes.size)
                    connection.outputStream.use { it.write(bytes) }
                }
                val status = connection.responseCode
                if (status != HttpURLConnection.HTTP_OK) throw ServerHttpException(status)
                val response = connection.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    val buffer = CharArray(2048)
                    val text = StringBuilder()
                    var length = reader.read(buffer)
                    while (length != -1) {
                        if (text.length + length > 16_384) throw JSONException("Response too large")
                        text.append(buffer, 0, length)
                        length = reader.read(buffer)
                    }
                    text.toString()
                }
                JSONObject(response)
            } finally {
                connection.disconnect()
            }
        }
}

internal fun DocumentRecord.toServerJson(): JSONObject = JSONObject()
    .put("title", title)
    .put("type", type.name)
    .put("deadline", deadline.toString())
    .put("amountMinor", amountMinor ?: JSONObject.NULL)
    .put("currency", currency?.name ?: JSONObject.NULL)
    .put("isPaid", isPaid)

internal fun readRecord(expectedId: String, json: JSONObject): DocumentRecord {
    if (json.get("id") != expectedId) throw JSONException("Unexpected record identifier")
    val amount = when (val value = json.get("amountMinor")) {
        JSONObject.NULL -> null
        is Long -> value
        is Int -> value.toLong()
        else -> throw JSONException("Invalid amount")
    }
    val record = DocumentRecord(
        id = expectedId,
        title = json.get("title") as? String ?: throw JSONException("Invalid title"),
        type = RecordType.valueOf(json.get("type") as? String ?: throw JSONException("Invalid type")),
        deadline = LocalDate.parse(json.get("deadline") as? String ?: throw JSONException("Invalid deadline")),
        amountMinor = amount,
        currency = if (json.get("currency") == JSONObject.NULL) null
            else RecordCurrency.valueOf(json.get("currency") as? String ?: throw JSONException("Invalid currency")),
        isPaid = json.get("isPaid") as? Boolean ?: throw JSONException("Invalid payment status")
    )
    if (RecordValidator.validate(record).isNotEmpty()) throw JSONException("Invalid record")
    return record
}
