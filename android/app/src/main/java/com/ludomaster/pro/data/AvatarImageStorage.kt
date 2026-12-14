package com.ludomaster.pro.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min

object AvatarImageStorage {
    private const val AVATAR_DIR = "custom_avatars"
    private const val TARGET_SIZE_PX = 384

    suspend fun importGalleryAvatar(
        context: Context,
        slotKey: String,
        sourceUri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            val resolver = context.contentResolver
            val safeKey = slotKey.lowercase().replace(Regex("[^a-z0-9_]"), "_")

            // 1. Read EXIF orientation first (best effort)
            val orientation = runCatching {
                resolver.openInputStream(sourceUri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL
            }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

            // 2. Decode dimensions without loading full bitmap into memory
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: throw IllegalStateException("Could not open selected image.")

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IllegalArgumentException("Selected file is not a valid image.")
            }

            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, TARGET_SIZE_PX * 2)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }

            val decoded = resolver.openInputStream(sourceUri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: throw IllegalStateException("Unable to decode image.")

            val oriented = applyExifOrientation(decoded, orientation)
            if (oriented !== decoded) {
                decoded.recycle()
            }

            val croppedSquare = centerCropAndScaleSquare(oriented, TARGET_SIZE_PX)
            if (croppedSquare !== oriented) {
                oriented.recycle()
            }

            val dir = File(context.filesDir, AVATAR_DIR).apply { mkdirs() }
            val outFile = File(dir, "avatar_${safeKey}_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                if (!croppedSquare.compress(Bitmap.CompressFormat.JPEG, 88, fos)) {
                    throw IllegalStateException("Failed to save avatar image.")
                }
            }
            croppedSquare.recycle()
            outFile.absolutePath
        }
    }

    suspend fun loadBitmapSafely(path: String?): Bitmap? = withContext(Dispatchers.IO) {
        if (path.isNullOrBlank()) return@withContext null
        runCatching {
            val file = File(path)
            if (!file.exists() || !file.isFile || file.length() <= 0L) return@withContext null
            BitmapFactory.decodeFile(file.absolutePath)
        }.getOrNull()
    }

    fun isValidAvatarFile(path: String?): Boolean {
        if (path.isNullOrBlank()) return false
        val file = File(path)
        return file.exists() && file.isFile && file.length() > 0L
    }

    fun deleteAvatarFile(path: String?) {
        if (path.isNullOrBlank()) return
        runCatching {
            val file = File(path)
            if (file.exists() && file.parentFile?.name == AVATAR_DIR) {
                file.delete()
            }
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, reqSize: Int): Int {
        var inSampleSize = 1
        val minDim = min(width, height)
        if (minDim > reqSize) {
            var half = minDim / 2
            while (half / inSampleSize >= reqSize) {
                inSampleSize *= 2
            }
        }
        return max(1, inSampleSize)
    }

    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(270f)
                matrix.postScale(-1f, 1f)
            }
            else -> return bitmap
        }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun centerCropAndScaleSquare(source: Bitmap, targetPx: Int): Bitmap {
        val side = min(source.width, source.height)
        val x = max(0, (source.width - side) / 2)
        val y = max(0, (source.height - side) / 2)
        val square = if (source.width == source.height) {
            source
        } else {
            Bitmap.createBitmap(source, x, y, side, side)
        }
        val finalSize = min(side, targetPx)
        return if (square.width == finalSize) {
            square
        } else {
            val scaled = Bitmap.createScaledBitmap(square, finalSize, finalSize, true)
            if (square !== source) square.recycle()
            scaled
        }
    }
}
