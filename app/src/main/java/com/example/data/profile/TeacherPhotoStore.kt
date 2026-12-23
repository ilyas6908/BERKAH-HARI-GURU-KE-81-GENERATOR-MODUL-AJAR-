package com.example.data.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/**
 * Per-user app-private store for the teacher's profile photo selected via the
 * zero-permission Android Photo Picker (ActivityResultContracts.PickVisualMedia).
 */
class TeacherPhotoStore(private val rootFilesDir: File) {

    private fun photoFile(userId: String): File {
        val safeUid = userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }
        val dir = File(rootFilesDir, "teacher_avatars")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "$safeUid.jpg")
    }

    suspend fun loadPhoto(userId: String): Bitmap? = withContext(Dispatchers.IO) {
        val file = photoFile(userId)
        if (!file.exists() || !file.isFile) return@withContext null
        try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (_: Exception) {
            null
        }
    }

    suspend fun savePhotoFromUri(
        context: Context,
        userId: String,
        uri: Uri,
        maxSizePx: Int = 512
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                SchoolAssetStore.readBoundedBytes(input, SchoolAssetStore.MAX_UPLOAD_BYTES)
            } ?: return@withContext Result.failure(IllegalStateException("Foto tidak dapat dibuka."))
            val decoded = SchoolAssetStore.decodeDownsampled(rawBytes, maxSizePx * 2)
                ?: return@withContext Result.failure(IllegalStateException("Format gambar tidak didukung."))
            val squared = centerCropSquareAndScale(decoded, maxSizePx)
            if (squared !== decoded) decoded.recycle()

            val target = photoFile(userId)
            FileOutputStream(target).use { out ->
                squared.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            Result.success(squared)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveBitmap(
        userId: String,
        bitmap: Bitmap,
        maxSizePx: Int = 512
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        try {
            val squared = centerCropSquareAndScale(bitmap, maxSizePx)
            val target = photoFile(userId)
            FileOutputStream(target).use { out ->
                squared.compress(Bitmap.CompressFormat.JPEG, 88, out)
            }
            Result.success(squared)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deletePhoto(userId: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val file = photoFile(userId)
            if (file.exists()) file.delete()
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    companion object {
        fun centerCropSquareAndScale(source: Bitmap, maxSizePx: Int): Bitmap {
            val side = minOf(source.width, source.height).coerceAtLeast(1)
            val offsetX = (source.width - side) / 2
            val offsetY = (source.height - side) / 2
            val cropped = Bitmap.createBitmap(source, offsetX, offsetY, side, side)
            if (side <= maxSizePx) return cropped
            val scaled = Bitmap.createScaledBitmap(cropped, maxSizePx, maxSizePx, true)
            if (scaled !== cropped) cropped.recycle()
            return scaled
        }
    }
}
