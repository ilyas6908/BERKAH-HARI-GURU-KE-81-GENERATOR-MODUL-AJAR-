package com.example.data.profile

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

enum class PdfHeaderTemplate(val label: String, val subtitle: String) {
    FORMAL_DINAS(
        label = "Formal Dinas",
        subtitle = "Garis ganda resmi teal-emas"
    ),
    MINIMALIS_MODERN(
        label = "Minimalis",
        subtitle = "Bersih & ringan tinta"
    ),
    BERWARNA_AKSEN(
        label = "Berwarna",
        subtitle = "Banner kop teal modern"
    );

    companion object {
        fun fromRaw(raw: String?): PdfHeaderTemplate =
            entries.firstOrNull { it.name == raw } ?: FORMAL_DINAS
    }
}

data class SchoolPrintAssets(
    val logo: Bitmap? = null,
    val teacherSignature: Bitmap? = null,
    val principalSignature: Bitmap? = null,
    val headerTemplate: PdfHeaderTemplate = PdfHeaderTemplate.FORMAL_DINAS
)

/**
 * Per-user app-private store for custom school logo and digital signatures (PNG preserving alpha),
 * selected via zero-permission Android Photo Picker (ActivityResultContracts.PickVisualMedia).
 */
class SchoolAssetStore(private val rootFilesDir: File) {

    enum class AssetKind(val prefix: String, val maxDimPx: Int) {
        SCHOOL_LOGO("logo", 256),
        TEACHER_SIGNATURE("sig_teacher", 420),
        PRINCIPAL_SIGNATURE("sig_principal", 420)
    }

    private fun safeUid(userId: String): String =
        userId.replace(Regex("[^a-zA-Z0-9_\\-]"), "_").ifBlank { "default" }

    private fun assetFile(userId: String, kind: AssetKind): File {
        val dir = File(rootFilesDir, "school_assets")
        if (!dir.exists()) dir.mkdirs()
        return File(dir, "${kind.prefix}_${safeUid(userId)}.png")
    }

    fun loadAssetSync(userId: String, kind: AssetKind): Bitmap? {
        val file = assetFile(userId, kind)
        if (!file.exists() || !file.isFile) return null
        return runCatching { BitmapFactory.decodeFile(file.absolutePath) }.getOrNull()
    }

    suspend fun loadAll(context: Context, userId: String): SchoolPrintAssets =
        withContext(Dispatchers.IO) {
            setActiveUserId(context, userId)
            SchoolPrintAssets(
                logo = loadAssetSync(userId, AssetKind.SCHOOL_LOGO),
                teacherSignature = loadAssetSync(userId, AssetKind.TEACHER_SIGNATURE),
                principalSignature = loadAssetSync(userId, AssetKind.PRINCIPAL_SIGNATURE),
                headerTemplate = getHeaderTemplate(context, userId)
            )
        }

    suspend fun saveFromUri(
        context: Context,
        userId: String,
        kind: AssetKind,
        uri: Uri
    ): Result<Bitmap> = withContext(Dispatchers.IO) {
        try {
            val rawBytes = context.contentResolver.openInputStream(uri)?.use { input ->
                readBoundedBytes(input, MAX_UPLOAD_BYTES)
            } ?: return@withContext Result.failure(IllegalStateException("Berkas gambar tidak dapat dibuka."))
            val decoded = decodeDownsampled(rawBytes, kind.maxDimPx * 2)
                ?: return@withContext Result.failure(IllegalStateException("Format gambar tidak didukung."))
            val scaled = scaleFit(decoded, kind.maxDimPx)
            if (scaled !== decoded) decoded.recycle()

            val target = assetFile(userId, kind)
            FileOutputStream(target).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Result.success(scaled)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteAsset(userId: String, kind: AssetKind): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                val file = assetFile(userId, kind)
                if (file.exists()) file.delete()
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    companion object {
        private const val PREFS_NAME = "ajarmerdeka_school_prefs"
        private const val KEY_ACTIVE_UID = "active_school_uid"
        private const val KEY_TEMPLATE_PREFIX = "pdf_header_template_"
        private const val KEY_ONBOARDING_DISMISSED_PREFIX = "onboarding_dismissed_"

        fun setActiveUserId(context: Context, userId: String) {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_ACTIVE_UID, userId)
                .apply()
        }

        fun getActiveUserId(context: Context): String =
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(KEY_ACTIVE_UID, "") ?: ""

        fun saveHeaderTemplate(context: Context, userId: String, template: PdfHeaderTemplate) {
            val key = KEY_TEMPLATE_PREFIX + userId.ifBlank { "default" }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(key, template.name)
                .apply()
        }

        fun getHeaderTemplate(context: Context, userId: String): PdfHeaderTemplate {
            val key = KEY_TEMPLATE_PREFIX + userId.ifBlank { "default" }
            val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getString(key, null)
            return PdfHeaderTemplate.fromRaw(raw)
        }

        fun isOnboardingDismissed(context: Context, userId: String): Boolean {
            val key = KEY_ONBOARDING_DISMISSED_PREFIX + userId.ifBlank { "default" }
            return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .getBoolean(key, false)
        }

        fun setOnboardingDismissed(context: Context, userId: String, dismissed: Boolean) {
            val key = KEY_ONBOARDING_DISMISSED_PREFIX + userId.ifBlank { "default" }
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(key, dismissed)
                .apply()
        }

        fun loadActiveAssetsSync(context: Context, userIdHint: String): SchoolPrintAssets {
            val uid = userIdHint.ifBlank { getActiveUserId(context) }
            val store = SchoolAssetStore(context.filesDir)
            return SchoolPrintAssets(
                logo = store.loadAssetSync(uid, AssetKind.SCHOOL_LOGO),
                teacherSignature = store.loadAssetSync(uid, AssetKind.TEACHER_SIGNATURE),
                principalSignature = store.loadAssetSync(uid, AssetKind.PRINCIPAL_SIGNATURE),
                headerTemplate = getHeaderTemplate(context, uid)
            )
        }

        const val MAX_UPLOAD_BYTES = 10 * 1024 * 1024 // 10 MB

        fun readBoundedBytes(input: java.io.InputStream, maxBytes: Int): ByteArray {
            val buffer = ByteArray(8192)
            val out = java.io.ByteArrayOutputStream()
            var total = 0
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                require(total <= maxBytes) { "Ukuran berkas melebihi batas aman 10 MB." }
                out.write(buffer, 0, read)
            }
            return out.toByteArray()
        }

        fun decodeDownsampled(rawBytes: ByteArray, reqMaxDimPx: Int): Bitmap? {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, bounds)
            val width = bounds.outWidth
            val height = bounds.outHeight
            if (width <= 0 || height <= 0) return null
            var sampleSize = 1
            while (maxOf(width / sampleSize, height / sampleSize) > reqMaxDimPx * 2) {
                sampleSize *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            return BitmapFactory.decodeByteArray(rawBytes, 0, rawBytes.size, opts)
        }

        fun scaleFit(source: Bitmap, maxDimPx: Int): Bitmap {
            val w = source.width.coerceAtLeast(1)
            val h = source.height.coerceAtLeast(1)
            val maxSide = maxOf(w, h)
            if (maxSide <= maxDimPx) return source
            val ratio = maxDimPx.toFloat() / maxSide.toFloat()
            val targetW = (w * ratio).toInt().coerceAtLeast(1)
            val targetH = (h * ratio).toInt().coerceAtLeast(1)
            return Bitmap.createScaledBitmap(source, targetW, targetH, true)
        }
    }
}
