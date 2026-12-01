package ua.kpi.energyforecast.pw06.data

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.file.Files
import java.nio.file.StandardCopyOption.ATOMIC_MOVE
import java.nio.file.StandardCopyOption.REPLACE_EXISTING
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.*
import ua.kpi.energyforecast.pw06.domain.EnergyReading
import ua.kpi.energyforecast.pw06.domain.readingDate

enum class ReadingFormat { CSV, JSON }

object ReadingFiles {
    const val MAX_READINGS = 10_000
    private const val MAX_BYTES = 8 * 1024 * 1024
    private const val CSV_HEADER = "building,date,kwh"
    private val fields = setOf("building", "date", "kwh")
    private val csvField = """("(?:[^"]|"")*"|[^",]*)"""
    private val csvRow = Regex("$csvField,$csvField,$csvField")
    private val decimal = Regex("[0-9]+(?:\\.[0-9]+)?(?:[eE][+-]?[0-9]+)?")

    fun read(input: InputStream): List<EnergyReading> {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var count = input.read(buffer)
        while (count != -1) {
            require(output.size() + count <= MAX_BYTES) { "Файл перевищує 8 МіБ." }
            output.write(buffer, 0, count)
            count = input.read(buffer)
        }
        val text = try {
            Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(output.toByteArray())).toString()
        } catch (_: CharacterCodingException) {
            throw IllegalArgumentException("Потрібен текстовий файл у кодуванні UTF-8.")
        }
        return decode(text)
    }

    fun decode(text: String): List<EnergyReading> {
        val body = text.removePrefix("\uFEFF").trim()
        require(body.isNotEmpty()) { "Файл порожній." }
        val readings = if (body.startsWith('{') || body.startsWith('[')) decodeJson(body) else decodeCsv(body)
        require(readings.size <= MAX_READINGS) { "Максимум $MAX_READINGS записів." }
        require(readings.distinctBy { it.key }.size == readings.size) { "У файлі повторюється об’єкт і дата." }
        return readings
    }

    fun encode(readings: List<EnergyReading>, format: ReadingFormat): String = when (format) {
        ReadingFormat.CSV -> buildString {
            appendLine(CSV_HEADER)
            for (row in readings) {
                append('"').append(row.building.replace("\"", "\"\"")).append("\",")
                append(row.date).append(',').append(canonicalKwh(row.kwh)).appendLine()
            }
        }
        ReadingFormat.JSON -> buildJsonObject {
            put("version", 1)
            putJsonArray("readings") {
                for (row in readings) {
                    addJsonObject {
                        put("building", row.building)
                        put("date", row.date.toString())
                        put("kwh", if (row.kwh == 0.0) 0.0 else row.kwh)
                    }
                }
            }
        }.toString()
    }

    private fun canonicalKwh(kwh: Double): String = if (kwh == 0.0) "0" else kwh.toString()

    /** Re-importing identical values is harmless. A conflict rejects the whole batch. */
    fun merge(existing: List<EnergyReading>, incoming: List<EnergyReading>): List<EnergyReading> {
        val merged = existing.associateByTo(linkedMapOf()) { it.key }
        for (row in incoming) {
            val saved = merged[row.key]
            require(saved == null || saved.kwh == row.kwh) {
                "Різні показники для «${row.building}» за ${row.date}. Імпорт скасовано."
            }
            merged.putIfAbsent(row.key, row)
        }
        require(merged.size <= MAX_READINGS) { "Максимум $MAX_READINGS записів." }
        return merged.values.toList()
    }

    private fun decodeCsv(text: String): List<EnergyReading> {
        val lines = text.lineSequence().iterator()
        require(lines.next() == CSV_HEADER) { "Очікується заголовок CSV: $CSV_HEADER." }
        return buildList {
            while (lines.hasNext()) {
                require(size < MAX_READINGS) { "Максимум $MAX_READINGS записів." }
                val row = lines.next()
                val number = size + 2
                require(row.length <= 512) { "Рядок $number задовгий." }
                val match = csvRow.matchEntire(row)
                require(match != null) { "Рядок $number має містити три поля CSV." }
                val (building, date, kwh) = match.groupValues.drop(1).map { field ->
                    if (field.startsWith('"')) field.substring(1, field.lastIndex).replace("\"\"", "\"") else field
                }
                add(parseRow(building, date, kwh, "Рядок $number"))
            }
        }
    }

    private fun decodeJson(text: String): List<EnergyReading> {
        val root = try {
            Json.parseToJsonElement(text) as? JsonObject
        } catch (_: SerializationException) {
            throw IllegalArgumentException("Некоректна структура JSON.")
        }
        require(root != null && root.keys == setOf("version", "readings") && root["version"] == JsonPrimitive(1)) {
            "Очікується JSON з version: 1 і масивом readings."
        }
        val rows = root["readings"] as? JsonArray
        require(rows != null && rows.size <= MAX_READINGS) { "Очікується масив до $MAX_READINGS записів." }
        return rows.mapIndexed { index, element ->
            val row = element as? JsonObject
            val label = "Запис ${index + 1}"
            require(row != null && row.keys == fields) { "$label має поля building, date та kwh." }
            val building = (row["building"] as? JsonPrimitive)?.takeIf { it.isString }
            val date = (row["date"] as? JsonPrimitive)?.takeIf { it.isString }
            val kwh = (row["kwh"] as? JsonPrimitive)?.takeUnless { it.isString }
            require(building != null && date != null && kwh != null) { "$label містить неправильні типи полів." }
            parseRow(building.content, date.content, kwh.content, label)
        }
    }

    private fun parseRow(building: String, date: String, kwh: String, label: String): EnergyReading = try {
        val value = kwh.takeIf { decimal.matches(it) }?.toDoubleOrNull()
        require(value != null) { "Некоректне числове поле kwh." }
        EnergyReading(building, readingDate(date), value)
    } catch (e: IllegalArgumentException) {
        throw IllegalArgumentException("$label: ${e.message}", e)
    }
}

class EnergyReadingStore(private val file: File) {
    private val csv = File(file.parentFile, "energy-readings-snapshot.csv")

    /** An explicit interchange snapshot, independent from authoritative JSON history.
     * Loading always goes through validation and conflict-safe merge in the ViewModel.
     */
    fun saveCsvSnapshot(readings: List<EnergyReading>) {
        writeAtomic(csv, ReadingFiles.encode(readings, ReadingFormat.CSV))
    }

    fun loadCsvSnapshot(): List<EnergyReading> {
        if (!csv.isFile) throw IOException("Внутрішня CSV-копія ще не збережена.")
        return csv.inputStream().use(ReadingFiles::read)
    }
    fun load(): List<EnergyReading> =
        if (file.exists()) file.inputStream().use(ReadingFiles::read) else emptyList()

    /** Reject invalid input before touching history, then preserve the original bytes before replacement. */
    fun recover(input: InputStream): List<EnergyReading> {
        val readings = ReadingFiles.read(input)
        require(readings.isNotEmpty()) { "Для відновлення потрібен файл із показниками." }
        if (!file.isFile) throw IOException("Пошкоджений файл історії відсутній.")
        val backup = Files.createTempFile(file.toPath().parent, "energy-readings-corrupt-", ".json")
        try {
            Files.copy(file.toPath(), backup, REPLACE_EXISTING)
        } catch (e: IOException) {
            Files.deleteIfExists(backup)
            throw e
        }
        save(readings)
        return readings
    }

    /** The old file stays intact if writing or the final atomic rename fails. */
    fun save(readings: List<EnergyReading>) {
        writeAtomic(file, ReadingFiles.encode(readings, ReadingFormat.JSON))
    }

    private fun writeAtomic(destination: File, text: String) {
        val temporary = Files.createTempFile(destination.toPath().parent, "readings-", ".tmp")
        try {
            Files.write(temporary, text.toByteArray(Charsets.UTF_8))
            Files.move(temporary, destination.toPath(), ATOMIC_MOVE, REPLACE_EXISTING)
        } finally {
            Files.deleteIfExists(temporary)
        }
    }
}
