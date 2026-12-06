package com.notalarm.app.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MediaStorageManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    val mediaRootDir: File
        get() = File(context.filesDir, "media").apply { mkdirs() }

    private val imagesDir: File
        get() = File(mediaRootDir, "images").apply { mkdirs() }

    private val audioDir: File
        get() = File(mediaRootDir, "audio").apply { mkdirs() }

    private val cameraCacheDir: File
        get() = File(context.cacheDir, "camera").apply { mkdirs() }

    suspend fun importImageFromUri(uri: Uri): String? = withContext(Dispatchers.IO) {
        val tempCopy = File(cameraCacheDir, "import_${UUID.randomUUID()}.tmp")
        try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(tempCopy).use { output ->
                    input.copyTo(output)
                }
            } ?: return@withContext null

            normalizeAndSaveImage(tempCopy)
        } catch (_: Exception) {
            null
        } finally {
            tempCopy.delete()
        }
    }

    fun createCameraTempImage(): Pair<File, Uri> {
        val file = File(cameraCacheDir, "cam_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        return file to uri
    }

    suspend fun commitCameraImage(tempFile: File): String? = withContext(Dispatchers.IO) {
        try {
            if (!tempFile.exists() || tempFile.length() == 0L) return@withContext null
            normalizeAndSaveImage(tempFile)
        } finally {
            tempFile.delete()
        }
    }

    fun createAudioOutputFile(): File {
        return File(audioDir, "rec_${UUID.randomUUID()}.m4a")
    }

    suspend fun deleteFiles(paths: List<String>) = withContext(Dispatchers.IO) {
        paths.forEach { path ->
            runCatching { File(path).delete() }
        }
    }

    suspend fun cleanupOrphanFiles(referencedPaths: Set<String>): Int = withContext(Dispatchers.IO) {
        var deleted = 0
        listOf(imagesDir, audioDir).forEach { dir ->
            dir.listFiles()?.forEach { file ->
                if (file.isFile && file.absolutePath !in referencedPaths) {
                    if (file.delete()) deleted++
                }
            }
        }
        deleted
    }

    private fun normalizeAndSaveImage(sourceFile: File): String? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(sourceFile.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val sampleSize = calculateInSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIM)
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = BitmapFactory.decodeFile(sourceFile.absolutePath, decodeOpts) ?: return null

        val orientation = runCatching {
            FileInputStream(sourceFile).use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            }
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val oriented = rotateIfNeeded(decoded, orientation)
        val finalBitmap = scaleDownIfNeeded(oriented, MAX_IMAGE_DIM)
        if (oriented !== decoded && oriented !== finalBitmap) decoded.recycle()

        val targetFile = File(imagesDir, "img_${UUID.randomUUID()}.jpg")
        FileOutputStream(targetFile).use { out ->
            finalBitmap.compress(Bitmap.CompressFormat.JPEG, 86, out)
        }
        if (finalBitmap !== decoded) finalBitmap.recycle() else decoded.recycle()
        return targetFile.absolutePath
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        var w = width
        var h = height
        while (w > maxDim * 2 || h > maxDim * 2) {
            inSampleSize *= 2
            w /= 2
            h /= 2
        }
        return inSampleSize
    }

    private fun rotateIfNeeded(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.preScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.preScale(1f, -1f)
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val maxCurrent = maxOf(bitmap.width, bitmap.height)
        if (maxCurrent <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / maxCurrent.toFloat()
        val targetW = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val targetH = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
    }

    companion object {
        private const val MAX_IMAGE_DIM = 1920
    }
}
