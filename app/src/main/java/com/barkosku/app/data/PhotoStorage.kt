package com.barkosku.app.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.core.content.FileProvider
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.roundToInt

private const val PHOTO_DIR = "item_photos"
const val ITEM_PHOTO_MAX_SIDE = 1600

fun ImageBitmap.toJpegBytes(): ByteArray {
    val stream = ByteArrayOutputStream()
    asAndroidBitmap().compress(Bitmap.CompressFormat.JPEG, 85, stream)
    return stream.toByteArray()
}

fun decodeScaledBitmap(context: Context, uri: Uri, maxSide: Int): Bitmap? = runCatching {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
            val scale = minOf(1f, maxSide.toFloat() / maxOf(info.size.width, info.size.height))
            decoder.setTargetSize(
                (info.size.width * scale).roundToInt().coerceAtLeast(1),
                (info.size.height * scale).roundToInt().coerceAtLeast(1),
            )
            // Hardware bitmaps can't be compressed to JPEG for upload.
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
        }
    } else {
        decodeScaledBitmapLegacy(context, uri, maxSide)
    }
}.getOrNull()

// Before Android 9, BitmapFactory ignores the EXIF orientation, so rotate manually.
private fun decodeScaledBitmapLegacy(context: Context, uri: Uri, maxSide: Int): Bitmap? {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    var sampleSize = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / (sampleSize * 2) >= maxSide) sampleSize *= 2
    val decoded = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sampleSize })
    } ?: return null
    val degrees = resolver.openInputStream(uri)?.use {
        when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
            else -> 0f
        }
    } ?: 0f
    val scale = minOf(1f, maxSide.toFloat() / maxOf(decoded.width, decoded.height))
    if (degrees == 0f && scale == 1f) return decoded
    val matrix = Matrix().apply {
        postScale(scale, scale)
        postRotate(degrees)
    }
    return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
}

fun createCameraPhotoUri(context: Context): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", newPhotoFile(context))

fun recoverCameraPhotoUri(context: Context, pendingUriString: String): Uri? {
    val fileName = Uri.parse(pendingUriString).lastPathSegment ?: return null
    val file = File(File(context.cacheDir, PHOTO_DIR), fileName)
    return if (file.length() > 0) Uri.parse(pendingUriString) else null
}

fun copyToLocalJpeg(context: Context, sourceUri: Uri): Uri? {
    val bitmap = decodeScaledBitmap(context, sourceUri, ITEM_PHOTO_MAX_SIDE) ?: return null
    val file = newPhotoFile(context)
    FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out) }
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

fun clearItemPhotos(context: Context) {
    File(context.cacheDir, PHOTO_DIR).listFiles()?.forEach { it.delete() }
}

fun deleteStaleItemPhotos(context: Context, keepUriStrings: Collection<String>, olderThanMillis: Long) {
    val keepFileNames = keepUriStrings.mapNotNull { Uri.parse(it).lastPathSegment }.toSet()
    val cutoff = System.currentTimeMillis() - olderThanMillis
    File(context.cacheDir, PHOTO_DIR).listFiles()?.forEach { file ->
        if (file.name !in keepFileNames && file.lastModified() < cutoff) file.delete()
    }
}

private fun newPhotoFile(context: Context): File {
    val dir = File(context.cacheDir, PHOTO_DIR).apply { mkdirs() }
    return File(dir, "${UUID.randomUUID()}.jpg")
}
