package ua.kpi.energyforecast.pw06

import android.graphics.Bitmap
import android.graphics.Color
import androidx.exifinterface.media.ExifInterface
import android.net.Uri
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import java.nio.file.Files
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream
import org.junit.After
import org.junit.Assert.*
import org.junit.Test
import ua.kpi.energyforecast.pw06.data.*
import ua.kpi.energyforecast.pw06.domain.EnergyReading
import ua.kpi.energyforecast.pw06.domain.EnergyReport

class DocumentsDeviceTest {
    private val app = InstrumentationRegistry.getInstrumentation().targetContext
    private val work = Files.createTempDirectory(app.cacheDir.toPath(), "pw06-documents").toFile()
    private val directory = File(work, "attachments")
    private val store = AttachmentStore(directory, app.contentResolver)

    @After fun deleteFixtures() { work.deleteRecursively() }

    @Test fun cameraExifOrientationsAffectBothThumbnailAndPreviewWithoutRewritingTheOriginal() {
        // Distinct corner colors verify rotation AND reflection, not dimensions alone.
        val red=Color.RED; val green=Color.GREEN; val blue=Color.BLUE; val yellow=Color.YELLOW
        val expected=listOf(
            listOf(red,green,blue,yellow), listOf(green,red,yellow,blue),
            listOf(yellow,blue,green,red), listOf(blue,yellow,red,green),
            listOf(red,blue,green,yellow), listOf(blue,red,yellow,green),
            listOf(yellow,green,blue,red), listOf(green,yellow,red,blue))
        for (orientation in 1..8) {
            val file=File(work,"orientation-$orientation.jpg")
            writeCornerPhoto(file)
            ExifInterface(file).apply { setAttribute(ExifInterface.TAG_ORIENTATION,orientation.toString());saveAttributes() }
            val original=file.readBytes()
            val item=store.import("Camera",Uri.fromFile(file))
            for(bitmap in listOf(store.thumbnail(item),(store.preview(item,0) as AttachmentPreview.Image).bitmap)) {
                assertEquals("Orientation $orientation",orientation>=5,bitmap.height>bitmap.width)
                val colors=listOf(bitmap.getPixel(bitmap.width/4,bitmap.height/4),bitmap.getPixel(bitmap.width*3/4,bitmap.height/4),
                    bitmap.getPixel(bitmap.width/4,bitmap.height*3/4),bitmap.getPixel(bitmap.width*3/4,bitmap.height*3/4))
                expected[orientation-1].zip(colors).forEach { (want,actual) ->
                    assertTrue("Orientation $orientation: corner color",kotlin.math.abs(Color.red(want)-Color.red(actual))<20 &&
                        kotlin.math.abs(Color.green(want)-Color.green(actual))<20 && kotlin.math.abs(Color.blue(want)-Color.blue(actual))<20)
                }
            }
            assertArrayEquals(original,File(File(directory,item.id),"content").readBytes())
            assertArrayEquals(original,file.readBytes())
        }
    }

    @Test fun damagedOptionalExifDoesNotDiscardADecodablePhoto() {
        val file=File(work,"damaged-exif.jpg")
        writeCornerPhoto(file)
        val jpeg=file.readBytes()
        val badExif=byteArrayOf(0xff.toByte(),0xd8.toByte(),0xff.toByte(),0xe1.toByte(),0,12,
            'E'.code.toByte(),'x'.code.toByte(),'i'.code.toByte(),'f'.code.toByte(),0,0,0,0,0,0)
        file.writeBytes(badExif+jpeg.drop(2))
        val item=store.import("Camera",Uri.fromFile(file))
        val image=(store.preview(item,0) as AttachmentPreview.Image).bitmap
        assertEquals(800,image.width);assertEquals(400,image.height)
        assertArrayEquals(file.readBytes(),File(File(directory,item.id),"content").readBytes())
        assertEquals(listOf(item),store.scan().items)
    }

    private fun writeCornerPhoto(file: File) {
        val bitmap=Bitmap.createBitmap(800,400,Bitmap.Config.ARGB_8888)
        val canvas=android.graphics.Canvas(bitmap)
        val paint=android.graphics.Paint()
        listOf(Color.RED,Color.GREEN,Color.BLUE,Color.YELLOW).forEachIndexed { index,color ->
            paint.color=color;val left=(index%2)*400f;val top=(index/2)*200f
            canvas.drawRect(left,top,left+400,top+200,paint)
        }
        file.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.JPEG,100,it)) };bitmap.recycle()
    }

    @Test fun rejectedFormatsLeaveNoPartialAttachmentOrDamageToTheHealthyFile() {
        val date = LocalDate.of(2026, 11, 1)
        val pdf = File(work, "healthy.pdf")
        EnergyPdf().write(EnergyReport("A", date, date, "", "", listOf(EnergyReading("A", date, 1.0))), pdf)
        val healthy = store.import("A", Uri.fromFile(pdf))
        for ((name, bytes) in listOf("broken.png" to byteArrayOf(1,2,3), "broken.pdf" to "%PDF-not a PDF".toByteArray(),
            "broken.docx" to byteArrayOf(80,75,1,2,3))) {
            val fixture = File(work, name).apply { writeBytes(bytes) }
            try { store.import("A", Uri.fromFile(fixture)); fail("Invalid format accepted: $name") }
            catch (_: IllegalArgumentException) { }
            catch (_: java.io.IOException) { }
            assertEquals(listOf(healthy), store.scan().items)
            assertEquals(1, directory.listFiles()!!.size)
        }
    }

    @Test fun missingContentAndInvalidMetadataAreIsolatedWithoutDeletingFiles() {
        val date = LocalDate.of(2026, 11, 1)
        val source = File(work, "report.pdf")
        EnergyPdf().write(EnergyReport("A", date, date, "", "", listOf(EnergyReading("A", date, 2.0))), source)
        val missing = store.import("A", Uri.fromFile(source))
        val invalid = store.import("A", Uri.fromFile(source))
        val healthy = store.import("A", Uri.fromFile(source))
        File(File(directory, missing.id), "content").delete()
        val metadata = File(File(directory, invalid.id), "metadata.json")
        val altered = org.json.JSONObject(metadata.readText()).put("size", -1).toString()
        metadata.writeText(altered)
        val result = store.scan()
        assertEquals(listOf(healthy), result.items)
        assertEquals(2, result.unreadable)
        assertEquals(altered, metadata.readText())
        assertTrue(File(directory, missing.id).isDirectory)
    }

    @Test fun unreadableMetadataDoesNotHideOtherAttachments() {
        val first = LocalDate.of(2026, 11, 1)
        val source = File(work, "report.pdf")
        EnergyPdf().write(EnergyReport("A", first, first, "", "", listOf(EnergyReading("A", first, 2.0))), source)
        val damaged = store.import("A", Uri.fromFile(source))
        val healthy = store.import("A", Uri.fromFile(source))
        val brokenMetadata = File(File(directory, damaged.id), "metadata.json").apply { writeText("{broken") }
        val listing = store.scan()
        assertEquals(listOf(healthy), listing.items)
        assertEquals(1, listing.unreadable)
        assertEquals("{broken", brokenMetadata.readText())
    }

    @Test fun reportRendersAllPagesAndSurvivesAttachmentRename() {
        val first = LocalDate.of(2026, 11, 1)
        val rows = (0L..30L).map { EnergyReading("Корпус А", first.plusDays(it), 20.0 + it) }
        val file = File(work, "report.pdf")
        EnergyPdf().write(EnergyReport("Корпус А", first, rows.last().date, "Авторка", "Огляд", rows), file)
        val item = store.import("Корпус А", Uri.fromFile(file))
        assertEquals(AttachmentKind.PDF, item.kind)
        store.rename(item, "Рахунок за період")
        val reloaded = AttachmentStore(directory, app.contentResolver).list().single()
        assertEquals("Рахунок за період", reloaded.name)
        assertEquals("Корпус А", reloaded.building)
        assertEquals(3, (store.preview(reloaded, 2) as AttachmentPreview.Image).pageCount)
        // The generated report opens directly, without first importing it as an attachment.
        assertEquals(3, renderPdfPage(file, 0).pageCount)
        assertEquals(3, renderPdfPage(file, 2).pageCount)
    }

    @Test fun photosAreSampledAndWordTextSurvivesZipImport() {
        val photo = File(work, "meter.png")
        Bitmap.createBitmap(800, 400, Bitmap.Config.ARGB_8888).let { bitmap ->
            photo.outputStream().use { assertTrue(bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)) }
            bitmap.recycle()
        }
        val picture = store.import("Корпус А", Uri.fromFile(photo))
        assertEquals(AttachmentKind.PHOTO, picture.kind)
        assertTrue(store.thumbnail(picture).width <= 240)

        val docx = File(work, "statement.docx")
        ZipOutputStream(docx.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("[Content_Types].xml"))
            zip.write("<Types/>".toByteArray())
            zip.closeEntry()
            zip.putNextEntry(ZipEntry("word/document.xml"))
            val xml = """
                <w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main">
                <w:body><w:p><w:r><w:t>Акт &amp; показник</w:t></w:r></w:p></w:body>
                </w:document>
            """.trimIndent()
            zip.write(xml.toByteArray())
            zip.closeEntry()
        }
        val document = store.import("Корпус Б", Uri.fromFile(docx))
        assertEquals(AttachmentKind.DOCX, document.kind)
        assertEquals("Акт & показник", (store.preview(document, 0) as AttachmentPreview.Text).value)
        assertEquals(setOf("Корпус А", "Корпус Б"), store.list().map { it.building }.toSet())
    }
}
