package io.appfactory.snapindex.platform

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.provider.OpenableColumns
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest

/** MediaStore reader strictly scoped to the `Screenshots` folder. */
class MediaStoreScreenshotSource(private val context: Context) : ScreenshotSource {
    override fun hasPermission(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val full =
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_IMAGES) ==
                    PackageManager.PERMISSION_GRANTED
            val partial =
                ContextCompat.checkSelfPermission(context, Manifest.permission.READ_MEDIA_VISUAL_USER_SELECTED) ==
                    PackageManager.PERMISSION_GRANTED
            return full || partial
        }
        val permission =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_IMAGES
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    @Suppress("DEPRECATION")
    override suspend fun list(limit: Int): List<ScreenshotRef> = withContext(Dispatchers.IO) {
        if (!hasPermission()) return@withContext emptyList()
        val (selection, args) =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                "${MediaStore.MediaColumns.RELATIVE_PATH} LIKE ?" to arrayOf("%Screenshots%")
            } else {
                "${MediaStore.MediaColumns.DATA} LIKE ?" to arrayOf("%/Screenshots/%")
            }
        val out = mutableListOf<ScreenshotRef>()
        val projection =
            arrayOf(
                MediaStore.Images.Media._ID,
                MediaStore.Images.Media.DISPLAY_NAME,
                MediaStore.Images.Media.DATE_ADDED,
            )
        runCatching {
            context.contentResolver
                .query(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    args,
                    "${MediaStore.Images.Media.DATE_ADDED} DESC",
                )?.use { c ->
                    val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
                    val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
                    val dateCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
                    while (c.moveToNext() && out.size < limit) {
                        val id = c.getLong(idCol)
                        val uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id)
                        val rawName = c.getString(nameCol).orEmpty().ifBlank { "Screenshot" }
                        out += ScreenshotRef("ms:$id", uri, rawName, c.getLong(dateCol) * MS)
                    }
                }
        }
        out
    }

    override suspend fun load(uri: Uri, maxDim: Int): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDim) sample *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded =
                context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    ?: return@runCatching null
            val degrees = readExifRotation(uri)
            if (degrees == 0f) {
                decoded
            } else {
                val matrix = Matrix().apply { postRotate(degrees) }
                Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).also {
                    if (it != decoded) decoded.recycle()
                }
            }
        }.getOrNull()
    }

    private fun readExifRotation(uri: Uri): Float = runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val orientation =
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                else -> 0f
            }
        } ?: 0f
    }.getOrDefault(0f)

    override suspend fun describe(uri: Uri): ScreenshotRef = withContext(Dispatchers.IO) {
        var name = "Shared image"
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) {
                    val queried = c.getString(0)?.trim()
                    if (!queried.isNullOrEmpty()) name = queried
                }
            }
        }
        ScreenshotRef("share:${sha256ContentOrUri(uri)}", uri, name, System.currentTimeMillis())
    }

    override suspend fun persistSharedCopy(key: String, bitmap: Bitmap): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, "shared_shots").apply { mkdirs() }
            val safeName = key.replace(Regex("[^A-Za-z0-9._-]"), "_") + ".jpg"
            val target = File(dir, safeName)
            val tmp = File(dir, "$safeName.tmp")
            FileOutputStream(tmp).use { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out) }
            if (!tmp.renameTo(target)) {
                tmp.copyTo(target, overwrite = true)
                tmp.delete()
            }
            Uri.fromFile(target)
        }.getOrNull()
    }

    private fun sha256ContentOrUri(uri: Uri): String {
        val digest = MessageDigest.getInstance("SHA-256")
        val hashedStream =
            runCatching {
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    val buf = ByteArray(STREAM_BUFFER_BYTES)
                    var remaining = MAX_HASH_BYTES
                    var anyRead = false
                    while (remaining > 0) {
                        val read = stream.read(buf, 0, minOf(buf.size, remaining))
                        if (read <= 0) break
                        digest.update(buf, 0, read)
                        remaining -= read
                        anyRead = true
                    }
                    anyRead
                } ?: false
            }.getOrDefault(false)
        if (!hashedStream) {
            digest.update(uri.toString().toByteArray(Charsets.UTF_8))
        }
        return digest.digest().take(HASH_BYTES).joinToString("") { "%02x".format(it) }
    }

    private companion object {
        const val MS = 1000L
        const val HASH_BYTES = 12
        const val JPEG_QUALITY = 88
        const val STREAM_BUFFER_BYTES = 8_192
        const val MAX_HASH_BYTES = 16 * 1024 * 1024
    }
}
