package io.appfactory.snapindex.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.LruCache
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.appfactory.snapindex.R
import io.appfactory.snapindex.data.ScreenshotEntity
import io.appfactory.snapindex.domain.ScreenshotBucket
import io.appfactory.snapindex.ui.theme.ElectricIndigo
import io.appfactory.snapindex.ui.theme.HighlighterMint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private const val THUMB_CACHE_SIZE = 32
private const val THUMB_DIM = 240

private object ThumbnailCache {
    val cache = LruCache<String, ImageBitmap>(THUMB_CACHE_SIZE)
}

fun clearThumbnailCache() {
    ThumbnailCache.cache.evictAll()
}

@Composable
fun rememberScreenshotBitmap(uriString: String?, maxDim: Int = THUMB_DIM): ImageBitmap? {
    val context = LocalContext.current
    val cacheKey = uriString?.let { "$it@$maxDim" }
    var bitmap by remember(cacheKey) {
        mutableStateOf(cacheKey?.let { ThumbnailCache.cache.get(it) })
    }
    LaunchedEffect(cacheKey) {
        if (uriString.isNullOrBlank()) {
            bitmap = null
            return@LaunchedEffect
        }
        val cached = cacheKey?.let { ThumbnailCache.cache.get(it) }
        if (cached != null) {
            bitmap = cached
            return@LaunchedEffect
        }
        val loaded = withContext(Dispatchers.IO) { decodeSampledBitmap(context, uriString, maxDim) }
        if (loaded != null && cacheKey != null) {
            ThumbnailCache.cache.put(cacheKey, loaded)
        }
        bitmap = loaded
    }
    return bitmap
}

private fun decodeSampledBitmap(context: Context, uriString: String, maxDim: Int): ImageBitmap? = runCatching {
    val uri = Uri.parse(uriString)
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@runCatching null
    var sample = 1
    while (maxOf(bounds.outWidth, bounds.outHeight) / sample > maxDim) sample *= 2
    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
    val decoded =
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream, null, opts)
        } ?: return@runCatching null
    val degrees = readExifRotation(context, uri)
    if (degrees == 0f) {
        decoded.asImageBitmap()
    } else {
        val matrix = Matrix().apply { postRotate(degrees) }
        Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true).let { rotated ->
            if (rotated != decoded) decoded.recycle()
            rotated.asImageBitmap()
        }
    }
}.getOrNull()

private fun readExifRotation(context: Context, uri: Uri): Float = runCatching {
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

@Composable
fun CardVisualBadge(entity: ScreenshotEntity, modifier: Modifier = Modifier, sizeDp: Int = 58) {
    val bitmap = rememberScreenshotBitmap(entity.uri)
    val ruleColor = MaterialTheme.colorScheme.outlineVariant
    val containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
    Box(
        modifier =
        modifier
            .size(sizeDp.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(containerColor)
            .border(1.dp, ruleColor, RoundedCornerShape(10.dp)),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.cd_thumbnail_format, entity.name),
                contentScale = ContentScale.Crop,
                modifier = Modifier.size(sizeDp.dp),
            )
        } else {
            EditorialCardMotif(entity = entity, modifier = Modifier.size(sizeDp.dp))
        }
    }
}

@Composable
private fun EditorialCardMotif(entity: ScreenshotEntity, modifier: Modifier = Modifier) {
    val accent =
        if (entity.bucketEnum == ScreenshotBucket.RECEIPTS || entity.tags.contains("qr")) {
            HighlighterMint
        } else {
            ElectricIndigo
        }
    val ink = MaterialTheme.colorScheme.onSurfaceVariant
    Canvas(modifier = modifier.padding(8.dp)) {
        when {
            entity.tags.contains("qr") || entity.bucketEnum == ScreenshotBucket.CODES_TICKETS ->
                drawQrMotif(accent, ink)
            entity.bucketEnum == ScreenshotBucket.RECEIPTS -> drawReceiptMotif(accent, ink)
            entity.bucketEnum == ScreenshotBucket.CHATS -> drawChatMotif(accent, ink)
            else -> {
                val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 4f))
                drawRoundRect(
                    color = accent.copy(alpha = 0.6f),
                    style = Stroke(width = 3f, pathEffect = dash),
                    cornerRadius = CornerRadius(8f, 8f),
                )
                drawCircle(
                    color = accent,
                    radius = size.width * 0.16f,
                    center = Offset(size.width * 0.5f, size.height * 0.5f),
                )
            }
        }
    }
}

private fun DrawScope.drawQrMotif(accent: Color, ink: Color) {
    val cell = size.width / 4f
    for (r in 0..3) {
        for (c in 0..3) {
            if ((r + c) % 2 == 0 || (r == 0 && c == 3)) {
                drawRect(
                    color = if (r < 2 && c < 2) accent else ink.copy(alpha = 0.7f),
                    topLeft = Offset(c * cell + 2f, r * cell + 2f),
                    size = Size(cell - 4f, cell - 4f),
                )
            }
        }
    }
}

private fun DrawScope.drawReceiptMotif(accent: Color, ink: Color) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = accent.copy(alpha = 0.2f),
        cornerRadius = CornerRadius(6f, 6f),
    )
    for (i in 0..3) {
        val y = h * (0.22f + i * 0.18f)
        drawLine(
            color = if (i == 3) accent else ink.copy(alpha = 0.55f),
            start = Offset(w * 0.16f, y),
            end = Offset(w * (if (i == 3) 0.6f else 0.84f), y),
            strokeWidth = if (i == 3) 5f else 3f,
        )
    }
}

private fun DrawScope.drawChatMotif(accent: Color, ink: Color) {
    val w = size.width
    val h = size.height
    drawRoundRect(
        color = ink.copy(alpha = 0.22f),
        topLeft = Offset(0f, h * 0.12f),
        size = Size(w * 0.72f, h * 0.28f),
        cornerRadius = CornerRadius(10f, 10f),
    )
    drawRoundRect(
        color = accent.copy(alpha = 0.78f),
        topLeft = Offset(w * 0.28f, h * 0.56f),
        size = Size(w * 0.72f, h * 0.28f),
        cornerRadius = CornerRadius(10f, 10f),
    )
}
