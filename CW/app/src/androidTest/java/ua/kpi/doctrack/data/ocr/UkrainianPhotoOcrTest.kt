package ua.kpi.doctrack.data.ocr

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import java.io.File
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UkrainianPhotoOcrTest {
    @Test
    fun recognizesUkrainianInvoiceAndHandlesBlankImage() = runBlocking<Unit> {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val photo = File.createTempFile("ukrainian-ocr-", ".png", context.cacheDir)
        val bitmap = Bitmap.createBitmap(1100, 420, Bitmap.Config.ARGB_8888)
        try {
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.WHITE)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.BLACK
                textSize = 66f
                typeface = Typeface.create("sans-serif", Typeface.NORMAL)
            }
            canvas.drawText("РАХУНОК", 75f, 120f, textPaint)
            canvas.drawText("До сплати: 425 гривень", 75f, 235f, textPaint)
            canvas.drawText("Термін: 01.12.2026", 75f, 350f, textPaint)
            photo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

            val text = recognizeUkrainianPhoto(context, Uri.fromFile(photo))
            assertTrue(text, text.contains("РАХУНОК", ignoreCase = true))
            assertTrue(text, text.contains("425"))
            assertTrue(text, text.contains("гривень", ignoreCase = true))

            canvas.drawColor(Color.WHITE)
            photo.outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertTrue(recognizeUkrainianPhoto(context, Uri.fromFile(photo)).isBlank())
        } finally {
            bitmap.recycle()
            photo.delete()
        }
    }
}
