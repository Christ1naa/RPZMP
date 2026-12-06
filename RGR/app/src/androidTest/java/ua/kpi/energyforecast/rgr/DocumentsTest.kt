package ua.kpi.energyforecast.rgr

import android.content.Context
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.*
import org.junit.Assert.*
import ua.kpi.energyforecast.rgr.data.*
import ua.kpi.energyforecast.rgr.domain.*
import java.io.File
import java.io.ByteArrayOutputStream
import java.util.UUID
import java.util.zip.ZipOutputStream
import java.util.zip.ZipEntry

class DocumentsTest {
    private lateinit var context:Context
    private lateinit var root:File
    private lateinit var input:File
    private lateinit var store:AttachmentStore
    @Before fun init() {
        context=ApplicationProvider.getApplicationContext()
        root=File(context.cacheDir,"rgr-test-${UUID.randomUUID()}").apply {mkdirs()}
        input=File(root,"input").apply {mkdirs()}
        store=AttachmentStore(File(root,"store"),context.contentResolver)
    }
    @After fun clean(){root.deleteRecursively()}
    @Test fun realMeterPhotoImportPreviewRenameExportAndDelete() {
        val source=File(input,"meter.jpg")
        InstrumentationRegistry.getInstrumentation().context.assets.open("electricity-meter-cc0.jpg").use { stream -> source.outputStream().use {stream.copyTo(it)} }
        val id=UUID.randomUUID().toString()
        val added=store.import(id,Uri.fromFile(source))
        assertEquals(AttachmentKind.PHOTO,added.kind)
        assertEquals(id,store.scan().items.single().building)
        val preview=store.preview(added,0) as AttachmentPreview.Image
        // Photo previews belong to the store's bitmap cache; clients must not recycle them.
        assertTrue(preview.bitmap.width>0)
        val renamed=store.rename(added,"Лічильник CC0.jpg")
        assertEquals(renamed.name,store.list().single().name)
        val output=ByteArrayOutputStream();store.export(renamed,output)
        assertArrayEquals(source.readBytes(),output.toByteArray())
        store.delete(renamed);assertTrue(store.list().isEmpty())
    }
    @Test fun pdfReportHasExpectedPagesAndReadablePreview() {
        val rows=(1..31).map { EnergyReading("Корпус",readingDate("2026-11-01").plusDays((it-1).toLong()),it.toDouble()) }
        val report=EnergyReport("Корпус",rows.first().date,rows.last().date,"Автор","Навчальна історія",rows)
        val file=File(input,"report.pdf");EnergyPdf().write(report,file)
        assertTrue(file.length()>1000)
        val added=store.import(UUID.randomUUID().toString(),Uri.fromFile(file))
        val preview=store.preview(added,2) as AttachmentPreview.Image
        assertEquals(3,preview.pageCount);preview.bitmap.recycle()
        assertEquals(496.0,report.totalKwh,0.0)
    }
    @Test fun docxTextPreviewAndInvalidFileRejection() {
        val file=File(input,"note.docx")
        ZipOutputStream(file.outputStream()).use { zip ->
            zip.putNextEntry(ZipEntry("[Content_Types].xml"));zip.write("<Types/>".toByteArray());zip.closeEntry()
            zip.putNextEntry(ZipEntry("word/document.xml"));zip.write("""<w:document xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main"><w:body><w:p><w:r><w:t>Паспорт енергетичного об’єкта</w:t></w:r></w:p></w:body></w:document>""".toByteArray());zip.closeEntry()
        }
        val added=store.import(UUID.randomUUID().toString(),Uri.fromFile(file))
        assertEquals("Паспорт енергетичного об’єкта",(store.preview(added,0) as AttachmentPreview.Text).value)
        val broken=File(input,"invalid.pdf").apply {writeText("not a PDF")}
        assertThrows(IllegalArgumentException::class.java){store.import(UUID.randomUUID().toString(),Uri.fromFile(broken))}
        assertEquals(1,store.list().size)
    }
}
