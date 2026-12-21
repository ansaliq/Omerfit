package com.example.core

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max

object MealPhotoHelper {

    private const val MAX_DIMENSION_PX = 1280
    private const val JPEG_QUALITY = 82

    fun createCaptureUri(context: Context): Uri {
        val dir = File(context.cacheDir, "meal_photos").apply { mkdirs() }
        val file = File(dir, "capture_${System.currentTimeMillis()}.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }

    suspend fun loadCompressedBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null

            var sampleSize = 1
            val longest = max(bounds.outWidth, bounds.outHeight)
            while (longest / sampleSize > MAX_DIMENSION_PX * 2) {
                sampleSize *= 2
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val decoded = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@runCatching null

            val rotation = readRotationDegrees(context, uri)
            val rotated = if (rotation != 0f) {
                val matrix = Matrix().apply { postRotate(rotation) }
                val res = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
                if (res != decoded) decoded.recycle()
                res
            } else decoded

            val scale = MAX_DIMENSION_PX.toFloat() / max(rotated.width, rotated.height).toFloat()
            if (scale < 1f) {
                val targetW = (rotated.width * scale).toInt().coerceAtLeast(1)
                val targetH = (rotated.height * scale).toInt().coerceAtLeast(1)
                val scaled = Bitmap.createScaledBitmap(rotated, targetW, targetH, true)
                if (scaled != rotated) rotated.recycle()
                scaled
            } else rotated
        }.getOrNull()
    }

    suspend fun saveOptionalLocalPhoto(context: Context, bitmap: Bitmap, photoKey: String): Boolean =
        withContext(Dispatchers.IO) {
            runCatching {
                val dir = File(context.filesDir, "saved_meal_photos").apply { mkdirs() }
                val safeKey = photoKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
                val file = File(dir, "$safeKey.jpg")
                FileOutputStream(file).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                }
                true
            }.getOrDefault(false)
        }

    fun getSavedLocalPhotoFile(context: Context, photoKey: String): File? {
        if (photoKey.isBlank()) return null
        val safeKey = photoKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
        val file = File(File(context.filesDir, "saved_meal_photos"), "$safeKey.jpg")
        return file.takeIf { it.exists() }
    }

    fun deleteSavedLocalPhoto(context: Context, photoKey: String) {
        if (photoKey.isBlank()) return
        val safeKey = photoKey.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").take(80)
        runCatching {
            File(File(context.filesDir, "saved_meal_photos"), "$safeKey.jpg").delete()
        }
    }

    private fun readRotationDegrees(context: Context, uri: Uri): Float = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            when (exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    }.getOrDefault(0f)
}
