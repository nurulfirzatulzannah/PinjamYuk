package com.example.pinjamyuk.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import kotlin.math.max

/**
 * Foto barang disimpan sebagai JPEG kecil (maks. 720 px) dalam Base64 di dokumen Firestore,
 * sehingga tidak membutuhkan Firebase Storage (yang memerlukan paket berbayar).
 */
object ImageUtils {

    private const val UPLOAD_MAX_SIDE = 720
    private const val JPEG_QUALITY = 70
    private const val MAX_BASE64_LENGTH = 600_000

    private val cache = object : LruCache<Int, Bitmap>(12 * 1024 * 1024) {
        override fun sizeOf(key: Int, value: Bitmap): Int = value.byteCount
    }

    /** Membaca gambar dari [uri], mengecilkan, lalu mengubahnya menjadi Base64. Null jika gagal. */
    fun encode(context: Context, uri: Uri): String? {
        return try {
            val resolver = context.contentResolver

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, UPLOAD_MAX_SIDE)
            }
            val decoded = resolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, options)
            } ?: return null

            val rotation = resolver.openInputStream(uri)?.use { readRotation(it) } ?: 0
            val prepared = prepare(decoded, rotation)

            val output = ByteArrayOutputStream()
            prepared.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, output)
            val base64 = Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
            if (base64.length > MAX_BASE64_LENGTH) null else base64
        } catch (e: Exception) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    /** Mengubah Base64 menjadi Bitmap dengan sisi terpanjang sekitar [maxSide] px. */
    fun decode(base64: String, maxSide: Int): Bitmap? {
        if (base64.isBlank()) return null
        val key = 31 * base64.hashCode() + maxSide
        cache.get(key)?.let { return it }
        return try {
            val bytes = Base64.decode(base64, Base64.NO_WRAP)
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
            val options = BitmapFactory.Options().apply {
                inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight, maxSide)
            }
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)?.also {
                cache.put(key, it)
            }
        } catch (e: IllegalArgumentException) {
            null
        } catch (e: OutOfMemoryError) {
            null
        }
    }

    private fun sampleSize(width: Int, height: Int, target: Int): Int {
        var sample = 1
        while (max(width, height) / sample > target * 2) sample *= 2
        return sample
    }

    private fun prepare(source: Bitmap, rotation: Int): Bitmap {
        val scale = UPLOAD_MAX_SIDE.toFloat() / max(source.width, source.height)
        val matrix = Matrix()
        if (scale < 1f) matrix.postScale(scale, scale)
        if (rotation != 0) matrix.postRotate(rotation.toFloat())
        return if (matrix.isIdentity) {
            source
        } else {
            Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
        }
    }

    private fun readRotation(stream: InputStream): Int =
        try {
            val exif = ExifInterface(stream)
            when (
                exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            ) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90
                ExifInterface.ORIENTATION_ROTATE_180 -> 180
                ExifInterface.ORIENTATION_ROTATE_270 -> 270
                else -> 0
            }
        } catch (e: IOException) {
            0
        }
}
