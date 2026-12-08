package com.kiperku.app.utils

import android.content.ContentResolver
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException

/** Mengubah foto galeri menjadi JPEG persegi kecil (Base64) agar muat di dokumen Firestore. */
object ImageUtils {

    private const val TARGET_SIZE = 320
    private const val JPEG_QUALITY = 80

    suspend fun encodeSquareJpegBase64(resolver: ContentResolver, uri: Uri): String =
        withContext(Dispatchers.IO) {
            // Baca bytes sekali saja agar tidak bergantung pada buka-tutup stream berulang
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw IOException("Gambar tidak dapat dibuka")
            if (bytes.isEmpty()) throw IOException("File gambar kosong")

            // 1) Baca ukuran saja
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                throw IOException("Bukan file gambar yang valid")
            }

            // 2) Decode dengan sampling agar hemat memori
            var sample = 1
            val minSide = minOf(bounds.outWidth, bounds.outHeight)
            while (minSide / (sample * 2) >= TARGET_SIZE) sample *= 2

            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
                ?: throw IOException("Gambar tidak dapat di-decode")

            // 3) Baca rotasi EXIF, crop tengah jadi persegi, lalu kecilkan ke TARGET_SIZE
            val rotation = readRotation(bytes)
            val cropSide = minOf(decoded.width, decoded.height)
            val cropX = ((decoded.width - cropSide) / 2).coerceAtLeast(0)
            val cropY = ((decoded.height - cropSide) / 2).coerceAtLeast(0)

            val scale = minOf(1f, TARGET_SIZE.toFloat() / cropSide)
            val matrix = Matrix().apply {
                if (rotation != 0) postRotate(rotation.toFloat())
                if (scale < 1f) postScale(scale, scale)
            }

            val cropped = try {
                Bitmap.createBitmap(decoded, cropX, cropY, cropSide, cropSide, matrix, true)
            } finally {
                if (!decoded.isRecycled) decoded.recycle()
            }

            val output = ByteArrayOutputStream()
            try {
                cropped.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            } finally {
                if (!cropped.isRecycled) cropped.recycle()
            }

            Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        }

    fun decodeBase64(encoded: String): Bitmap? = try {
        val bytes = Base64.decode(encoded, Base64.DEFAULT)
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
    } catch (e: IllegalArgumentException) {
        null
    }

    private fun readRotation(bytes: ByteArray): Int = try {
        ByteArrayInputStream(bytes).use { stream ->
            when (
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        }
    } catch (e: Exception) {
        0
    }
}