package ua.kpi.doctrack.data.ocr

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.annotation.RequiresApi
import com.googlecode.tesseract.android.TessBaseAPI
import java.io.File
import java.io.IOException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

private const val MAX_PHOTO_EDGE = 2048
private const val MODEL = "ukr.traineddata"
private const val MODEL_DIRECTORY = "tesseract-4.1.0"
private val recognitionLock = Mutex()

/** Reads the selected image on demand and returns text without retaining the photo. */
internal suspend fun recognizeUkrainianPhoto(context: Context, uri: Uri): String =
    withContext(Dispatchers.IO) {
        recognitionLock.withLock {
            val modelDirectory = prepareModel(context)
            val image = decodePhoto(context.contentResolver, uri)
            try {
                val engine = TessBaseAPI()
                try {
                    check(engine.init(modelDirectory.absolutePath, "ukr")) {
                        "The Ukrainian OCR model could not be initialized"
                    }
                    engine.setImage(image)
                    engine.getUTF8Text().orEmpty().trim()
                } finally {
                    engine.recycle()
                }
            } finally {
                image.recycle()
            }
        }
    }

private fun prepareModel(context: Context): File {
    val root = File(context.noBackupFilesDir, MODEL_DIRECTORY)
    val directory = File(root, "tessdata")
    val model = File(directory, MODEL)
    if (model.isFile && model.length() > 0) return root
    if (!directory.mkdirs() && !directory.isDirectory) throw IOException("Cannot prepare OCR model")

    val temporary = File.createTempFile("ukr-", ".tmp", directory)
    try {
        context.assets.open("ocr/$MODEL").use { source ->
            temporary.outputStream().use { source.copyTo(it) }
        }
        Files.move(
            temporary.toPath(), model.toPath(),
            StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING
        )
    } finally {
        temporary.delete()
    }
    return root
}

private fun decodePhoto(resolver: ContentResolver, uri: Uri): Bitmap =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) decodeModernPhoto(resolver, uri)
    else decodeLegacyPhoto(resolver, uri)

@RequiresApi(Build.VERSION_CODES.P)
private fun decodeModernPhoto(resolver: ContentResolver, uri: Uri): Bitmap =
    ImageDecoder.decodeBitmap(ImageDecoder.createSource(resolver, uri)) { decoder, info, _ ->
        decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        decoder.isMutableRequired = false
        val size = info.size
        val longestEdge = maxOf(size.width, size.height)
        if (longestEdge > MAX_PHOTO_EDGE) {
            val scale = MAX_PHOTO_EDGE.toDouble() / longestEdge
            decoder.setTargetSize(
                (size.width * scale).toInt().coerceAtLeast(1),
                (size.height * scale).toInt().coerceAtLeast(1)
            )
        }
    }

private fun decodeLegacyPhoto(resolver: ContentResolver, uri: Uri): Bitmap {
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw IOException("Invalid photo")

    var sample = 1
    val edge = maxOf(bounds.outWidth, bounds.outHeight)
    while (edge / sample > MAX_PHOTO_EDGE) sample *= 2
    val options = BitmapFactory.Options().apply { inSampleSize = sample }
    val image = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        ?: throw IOException("Cannot decode photo")
    try {
        val orientation = try {
            resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
            }
        } catch (_: IOException) {
            null
        }
        val transform = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> transform.setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> transform.setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> transform.setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                transform.setRotate(90f)
                transform.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> transform.setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                transform.setRotate(-90f)
                transform.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> transform.setRotate(-90f)
            else -> return image
        }
        return Bitmap.createBitmap(image, 0, 0, image.width, image.height, transform, true)
            .also { if (it !== image) image.recycle() }
    } catch (error: RuntimeException) {
        image.recycle()
        throw error
    }
}
