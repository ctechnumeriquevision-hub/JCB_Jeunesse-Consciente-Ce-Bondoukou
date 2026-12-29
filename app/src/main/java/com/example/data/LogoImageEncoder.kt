package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

object LogoImageEncoder {
    private const val MAX_DIM_PX = 256
    private const val MAX_DATA_URL_CHARS = 280_000

    suspend fun encodeUriToDataUrl(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val original = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: return@withContext Result.failure(IllegalArgumentException("Impossible de lire l'image sélectionnée."))

            val scaled = scaleDown(original, MAX_DIM_PX)
            if (scaled !== original) {
                original.recycle()
            }

            // Try crisp PNG first (preserves transparency); fall back to JPEG if too large
            val pngBytes = ByteArrayOutputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 100, out)
                out.toByteArray()
            }
            val pngUrl = "data:image/png;base64," + Base64.encodeToString(pngBytes, Base64.NO_WRAP)
            if (pngUrl.length <= MAX_DATA_URL_CHARS) {
                scaled.recycle()
                return@withContext Result.success(pngUrl)
            }

            var quality = 88
            while (quality >= 50) {
                val jpgBytes = ByteArrayOutputStream().use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    out.toByteArray()
                }
                val jpgUrl = "data:image/jpeg;base64," + Base64.encodeToString(jpgBytes, Base64.NO_WRAP)
                if (jpgUrl.length <= MAX_DATA_URL_CHARS) {
                    scaled.recycle()
                    return@withContext Result.success(jpgUrl)
                }
                quality -= 10
            }
            scaled.recycle()
            Result.failure(IllegalStateException("L'image est trop volumineuse. Choisissez un logo plus simple."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun encodeAnnouncementUriToDataUrl(context: Context, uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            val original = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it) }
                ?: return@withContext Result.failure(IllegalArgumentException("Impossible de lire l'image sélectionnée."))

            val scaled = scaleDown(original, 720)
            if (scaled !== original) {
                original.recycle()
            }

            var quality = 82
            while (quality >= 35) {
                val jpgBytes = ByteArrayOutputStream().use { out ->
                    scaled.compress(Bitmap.CompressFormat.JPEG, quality, out)
                    out.toByteArray()
                }
                val jpgUrl = "data:image/jpeg;base64," + Base64.encodeToString(jpgBytes, Base64.NO_WRAP)
                if (jpgUrl.length <= MAX_DATA_URL_CHARS) {
                    scaled.recycle()
                    return@withContext Result.success(jpgUrl)
                }
                quality -= 10
            }
            scaled.recycle()
            Result.failure(IllegalStateException("Image trop volumineuse. Choisissez une image plus légère."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeDataUrl(dataUrl: String?): Bitmap? {
        if (dataUrl.isNullOrBlank() || !dataUrl.startsWith("data:image/")) return null
        val commaIndex = dataUrl.indexOf(',')
        if (commaIndex <= 0 || commaIndex >= dataUrl.length - 1) return null
        return try {
            val base64 = dataUrl.substring(commaIndex + 1)
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } catch (_: Exception) {
            null
        }
    }

    private fun scaleDown(bitmap: Bitmap, maxDim: Int): Bitmap {
        val w = bitmap.width
        val h = bitmap.height
        val longest = max(w, h)
        if (longest <= maxDim || longest <= 0) return bitmap
        val ratio = maxDim.toFloat() / longest.toFloat()
        val newW = (w * ratio).roundToInt().coerceAtLeast(1)
        val newH = (h * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, newW, newH, true)
    }
}
