package ua.kpi.energyforecast.rgr.data

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.LruCache
import android.util.Xml
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.util.UUID
import java.util.zip.ZipFile
import org.json.JSONObject
import org.json.JSONException
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserException

enum class AttachmentKind(val label: String) { PHOTO("Фото"), PDF("PDF"), DOCX("DOCX") }

data class Attachment(
    val id: String, val building: String, val kind: AttachmentKind, val name: String,
    val addedAt: Long, val size: Long
)

data class AttachmentListing(val items: List<Attachment>, val unreadable: Int)

sealed interface AttachmentPreview {
    data class Image(val bitmap: Bitmap, val pageCount: Int? = null) : AttachmentPreview
    data class Text(val value: String, val shortened: Boolean) : AttachmentPreview
}

class AttachmentStore(private val root: File, private val resolver: ContentResolver) {
    private val photos = object : LruCache<String, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.allocationByteCount
    }

    private fun attachmentDirectories(): List<File> =
        (storage().listFiles() ?: throw IOException("Сховище вкладень недоступне."))
            .filter { it.isDirectory && runCatching { UUID.fromString(it.name).toString() }.getOrNull() == it.name }

    fun list(): List<Attachment> = scan().items

    fun scan(): AttachmentListing {
        val directories = attachmentDirectories()
        val items = directories.mapNotNull { directory ->
            try {
                val metadataFile = File(directory, "metadata.json")
                require(metadataFile.length() in 1..16_384) { "Некоректний розмір метаданих." }
                val obj = JSONObject(android.util.AtomicFile(metadataFile).openRead().bufferedReader().use { it.readText() })
                val contentFile = File(directory, "content")
                require(contentFile.isFile && contentFile.length() in 1..20L * 1024 * 1024)
                require(obj.getLong("size") == contentFile.length() && obj.getLong("addedAt") >= 0)
                require(obj.getString("building").let { it.isNotBlank() && it.length <= 100 && it.none(Char::isISOControl) })
                require(obj.getString("name").let { it.isNotBlank() && it.length <= 120 && it.none(Char::isISOControl) })
                Attachment(directory.name, obj.getString("building"), AttachmentKind.valueOf(obj.getString("kind")),
                    obj.getString("name"), obj.getLong("addedAt"), obj.getLong("size"))
            } catch (_: IOException) {
                null
            } catch (_: JSONException) {
                null
            } catch (_: IllegalArgumentException) {
                null
            } catch (_: SecurityException) {
                null
            }
        }
        return AttachmentListing(items, directories.size - items.size)
    }

    fun import(building: String, uri: Uri): Attachment {
        require(attachmentDirectories().size < 200) { "Досягнуто ліміту 200 вкладень." }
        val staging = File(storage(), ".import-${UUID.randomUUID()}").apply { check(mkdir()) { "Не вдалося створити тимчасовий каталог." } }
        val id = UUID.randomUUID().toString()
        try {
            val content = File(staging, "content")
            val source = resolver.openInputStream(uri) ?: throw IOException("Вибраний файл недоступний.")
            source.use { input -> content.outputStream().use { copyBounded(input, it, 20 * 1024 * 1024) } }
            val kind = identify(content)
            val name = displayName(uri)?.trim()?.takeIf { it.isNotEmpty() }
                ?.filterNot(Char::isISOControl)?.take(120)?.takeIf { it.isNotBlank() } ?: kind.label
            return Attachment(id, building, kind, name, System.currentTimeMillis(), content.length()).also {
                File(staging, "metadata.json").writeText(metadata(it))
                check(staging.renameTo(File(root, id))) { "Не вдалося зберегти вкладення." }
            }
        } finally {
            File(staging, "content").delete()
            File(staging, "metadata.json").delete()
            staging.delete()
        }
    }

    fun rename(attachment: Attachment, input: String): Attachment {
        val name = input.trim()
        require(name.length in 1..120 && name.none(Char::isISOControl)) { "Назва має містити від 1 до 120 символів." }
        val updated = attachment.copy(name = name)
        val folder = File(root, updated.id)
        val atomic = android.util.AtomicFile(File(folder, "metadata.json"))
        val output = atomic.startWrite()
        try {
            output.write(metadata(updated).toByteArray(Charsets.UTF_8))
            atomic.finishWrite(output)
        } catch (e: Exception) {
            atomic.failWrite(output)
            throw e
        }
        return updated
    }

    fun thumbnail(attachment: Attachment): Bitmap {
        require(attachment.kind == AttachmentKind.PHOTO)
        return photo(attachment, 240)
    }

    fun preview(attachment: Attachment, page: Int): AttachmentPreview {
        val file = content(attachment)
        return when (attachment.kind) {
            AttachmentKind.PHOTO -> AttachmentPreview.Image(photo(attachment, 1400))
            AttachmentKind.PDF -> renderPdfPage(file, page)
            AttachmentKind.DOCX -> readDocx(file)
        }
    }

    private fun photo(attachment: Attachment, edge: Int): Bitmap {
        val key = "${attachment.id}/$edge"
        return photos.get(key) ?: decodePhoto(content(attachment), edge).also { photos.put(key, it) }
    }

    fun export(attachment: Attachment, output: OutputStream) {
        content(attachment).inputStream().use { it.copyTo(output) }
    }

    fun delete(attachment: Attachment) {
        // Same-directory rename hides metadata/content together, then remove known files only.
        val original = File(root, attachment.id)
        val removed = File(root, ".delete-${UUID.randomUUID()}")
        check(original.renameTo(removed)) { "Не вдалося видалити вкладення." }
        photos.evictAll()
        File(removed, "content").delete()
        File(removed, "metadata.json").delete()
        removed.delete()
    }

    private fun content(attachment: Attachment) = File(File(root, attachment.id), "content")

    private fun storage(): File {
        if (!root.isDirectory && !root.mkdirs() && !root.isDirectory) throw IOException("Сховище вкладень недоступне.")
        return root
    }

    private fun displayName(uri: Uri): String? =
        runCatching {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use {
                if (it.moveToFirst()) it.getString(0) else null
            }
        }.getOrNull()

    private fun metadata(attachment: Attachment): String = JSONObject()
        .put("building", attachment.building).put("kind", attachment.kind.name)
        .put("name", attachment.name).put("addedAt", attachment.addedAt).put("size", attachment.size).toString()

    private fun identify(file: File): AttachmentKind {
        val signature = ByteArray(5)
        file.inputStream().use { input ->
            var length = 0
            while (length < signature.size) {
                val count = input.read(signature, length, signature.size - length)
                if (count == -1) break
                length += count
            }
        }
        if (String(signature, Charsets.US_ASCII) == "%PDF-") {
            withPdf(file) { require(it.pageCount > 0) { "PDF не має сторінок." } }
            return AttachmentKind.PDF
        }
        if (signature[0] == 'P'.code.toByte() && signature[1] == 'K'.code.toByte()) {
            readDocx(file)
            return AttachmentKind.DOCX
        }
        val bounds = photoBounds(file)
        require(bounds.outMimeType in supportedPhotos) { "Підтримуються JPEG, PNG, WebP, PDF і DOCX." }
        decodePhoto(file, 240, bounds).recycle()
        return AttachmentKind.PHOTO
    }
}

private val supportedPhotos = setOf("image/jpeg", "image/png", "image/webp")

private fun photoBounds(file: File) = BitmapFactory.Options().apply {
    inJustDecodeBounds = true
    BitmapFactory.decodeFile(file.path, this)
}

private fun decodePhoto(file: File, edge: Int, bounds: BitmapFactory.Options = photoBounds(file)): Bitmap {
    require(bounds.outWidth > 0 && bounds.outHeight > 0) { "Зображення пошкоджено." }
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > edge) sample *= 2
    val bitmap = BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = sample })
        ?: throw IOException("Зображення неможливо відкрити.")
    // Sample first to bound both allocations. Camera JPEGs commonly store portrait
    // orientation in EXIF instead of rotating pixels. Apply the same rule to cached
    // thumbnails and previews; never rewrite the imported original or its metadata.
    val transform = Matrix()
    try {
        val exif = ExifInterface(file)
        if (exif.isFlipped) transform.postScale(-1f, 1f)
        transform.postRotate(exif.rotationDegrees.toFloat())
    } catch (_: IOException) {
        // A decodable image with unreadable optional EXIF still remains viewable.
    }
    if (transform.isIdentity) return bitmap
    return try {
        Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, transform, true)
    } finally {
        bitmap.recycle()
    }
}

private inline fun <T> withPdf(file: File, block: (PdfRenderer) -> T): T {
    val descriptor = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    val renderer = try {
        PdfRenderer(descriptor)
    } catch (e: Exception) {
        descriptor.close()
        throw IOException("PDF пошкоджено або він захищений паролем.", e)
    }
    return renderer.use(block)
}

/** Decode one bounded page at a time; used for attachments and the persistent generated report. */
internal fun renderPdfPage(file: File, index: Int): AttachmentPreview.Image = withPdf(file) { pdf ->
    pdf.openPage(index).use { page ->
        require(page.width > 0 && page.height > 0) { "Сторінка має некоректні розміри." }
        val scale = (1440f / maxOf(page.width, page.height)).coerceAtMost(2f)
        val image = Bitmap.createBitmap((page.width * scale).toInt().coerceAtLeast(1),
            (page.height * scale).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        image.eraseColor(Color.WHITE)
        page.render(image, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        AttachmentPreview.Image(image, pdf.pageCount)
    }
}

private fun readDocx(file: File): AttachmentPreview.Text = try {
    ZipFile(file).use { zip ->
        val entry = zip.getEntry("word/document.xml")
        require(entry != null && zip.getEntry("[Content_Types].xml") != null) { "Файл не є документом DOCX." }
        val bytes = ByteArrayOutputStream()
        zip.getInputStream(entry).use { copyBounded(it, bytes, 4 * 1024 * 1024) }
        parseWordText(bytes.toByteArray())
    }
} catch (e: XmlPullParserException) {
    throw IOException("DOCX містить пошкоджений XML.", e)
}

private fun parseWordText(bytes: ByteArray): AttachmentPreview.Text {
    val xml = Xml.newPullParser()
    xml.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, true)
    xml.setFeature(XmlPullParser.FEATURE_PROCESS_DOCDECL, false)
    xml.setInput(bytes.inputStream(), null)
    var event = xml.nextToken()
    while (event == XmlPullParser.TEXT || event == XmlPullParser.IGNORABLE_WHITESPACE ||
        event == XmlPullParser.COMMENT || event == XmlPullParser.PROCESSING_INSTRUCTION) event = xml.nextToken()
    val namespace = xml.namespace
    require(event == XmlPullParser.START_TAG && xml.name == "document" && namespace in setOf(
        "http://schemas.openxmlformats.org/wordprocessingml/2006/main",
        "http://purl.oclc.org/ooxml/wordprocessingml/main"
    )) { "Некоректна структура тексту DOCX." }
    val output = StringBuilder()
    var inText = false
    var shortened = false
    while (event != XmlPullParser.END_DOCUMENT) {
        require(event != XmlPullParser.DOCDECL) { "DOCX містить непідтримуване оголошення XML." }
        if (event == XmlPullParser.START_TAG && xml.namespace == namespace && xml.name == "t") inText = true
        val chunk = when {
            inText && event in textXmlEvents -> xml.text.orEmpty()
            event == XmlPullParser.END_TAG && xml.namespace == namespace && xml.name == "p" -> "\n"
            event == XmlPullParser.START_TAG && xml.namespace == namespace && xml.name == "tab" -> "\t"
            event == XmlPullParser.START_TAG && xml.namespace == namespace && xml.name == "br" -> "\n"
            else -> ""
        }
        val remaining = 24_000 - output.length
        output.append(chunk.take(remaining))
        if (chunk.length > remaining) shortened = true
        if (event == XmlPullParser.END_TAG && xml.namespace == namespace && xml.name == "t") inText = false
        event = xml.nextToken()
    }
    return AttachmentPreview.Text(output.toString().trim(), shortened)
}

private val textXmlEvents = setOf(XmlPullParser.TEXT, XmlPullParser.CDSECT, XmlPullParser.ENTITY_REF)

private fun copyBounded(input: InputStream, output: OutputStream, limit: Int) {
    val buffer = ByteArray(8192)
    var total = 0
    while (true) {
        val count = input.read(buffer)
        if (count == -1) break
        total += count
        require(total <= limit) { "Файл або його внутрішній вміст перевищує допустимий розмір." }
        output.write(buffer, 0, count)
    }
}
