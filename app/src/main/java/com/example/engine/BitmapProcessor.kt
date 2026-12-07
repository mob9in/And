package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrixColorFilter
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.media.ExifInterface
import android.net.Uri
import android.os.Build
import androidx.annotation.DrawableRes
import com.example.model.EditState
import kotlin.math.max
import kotlin.math.roundToInt

object BitmapProcessor {

    private const val DEFAULT_MAX_EDGE = 2048
    private const val THUMBNAIL_MAX_EDGE = 180

    fun loadFromUri(
        context: Context,
        uri: Uri,
        maxEdge: Int = DEFAULT_MAX_EDGE
    ): Bitmap? {
        return runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = false
                    val w = info.size.width
                    val h = info.size.height
                    val largest = max(w, h)
                    if (largest > maxEdge && largest > 0) {
                        val scale = maxEdge.toFloat() / largest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).roundToInt().coerceAtLeast(1),
                            (h * scale).roundToInt().coerceAtLeast(1)
                        )
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, bounds)
                }
                val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return null

                val orientation = context.contentResolver.openInputStream(uri)?.use { stream ->
                    ExifInterface(stream).getAttributeInt(
                        ExifInterface.TAG_ORIENTATION,
                        ExifInterface.ORIENTATION_NORMAL
                    )
                } ?: ExifInterface.ORIENTATION_NORMAL

                val oriented = applyExifOrientation(raw, orientation)
                scaleDownIfNeeded(oriented, maxEdge)
            }
        }.getOrNull()
    }

    fun loadFromDrawable(
        context: Context,
        @DrawableRes resId: Int,
        maxEdge: Int = DEFAULT_MAX_EDGE
    ): Bitmap? {
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeResource(context.resources, resId, bounds)
            val opts = BitmapFactory.Options().apply {
                inSampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxEdge)
                inPreferredConfig = Bitmap.Config.ARGB_8888
            }
            val decoded = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
            scaleDownIfNeeded(decoded, maxEdge)
        }.getOrNull()
    }

    fun createThumbnail(source: Bitmap, maxEdge: Int = THUMBNAIL_MAX_EDGE): Bitmap {
        return scaleDownIfNeeded(source, maxEdge)
    }

    fun renderOriented(
        source: Bitmap,
        rotationDegrees: Int,
        flipHorizontal: Boolean,
        flipVertical: Boolean
    ): Bitmap {
        val normRot = ((rotationDegrees % 360) + 360) % 360
        if (normRot == 0 && !flipHorizontal && !flipVertical) return source
        val matrix = Matrix().apply {
            postRotate(normRot.toFloat())
            postScale(
                if (flipHorizontal) -1f else 1f,
                if (flipVertical) -1f else 1f
            )
        }
        return Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    }

    fun renderFinalBitmap(source: Bitmap, editState: EditState): Bitmap {
        val oriented = renderOriented(
            source = source,
            rotationDegrees = editState.rotationDegrees,
            flipHorizontal = editState.flipHorizontal,
            flipVertical = editState.flipVertical
        )

        val rect = editState.cropRect.clamped()
        val cropX = (rect.left * oriented.width).roundToInt().coerceIn(0, oriented.width - 1)
        val cropY = (rect.top * oriented.height).roundToInt().coerceIn(0, oriented.height - 1)
        val cropW = (rect.width * oriented.width).roundToInt().coerceIn(1, oriented.width - cropX)
        val cropH = (rect.height * oriented.height).roundToInt().coerceIn(1, oriented.height - cropY)

        val cropped = if (cropX == 0 && cropY == 0 && cropW == oriented.width && cropH == oriented.height) {
            oriented
        } else {
            Bitmap.createBitmap(oriented, cropX, cropY, cropW, cropH)
        }

        val output = Bitmap.createBitmap(cropped.width, cropped.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            colorFilter = ColorMatrixColorFilter(ColorFilterEngine.buildAndroidColorMatrix(editState))
        }
        canvas.drawBitmap(cropped, 0f, 0f, paint)

        if (cropped !== oriented && cropped !== source) cropped.recycle()
        if (oriented !== source) oriented.recycle()
        return output
    }

    fun calculateOutputDimensions(
        orientedWidth: Int,
        orientedHeight: Int,
        editState: EditState
    ): Pair<Int, Int> {
        if (orientedWidth <= 0 || orientedHeight <= 0) return 0 to 0
        val rect = editState.cropRect.clamped()
        val w = (rect.width * orientedWidth).roundToInt().coerceIn(1, orientedWidth)
        val h = (rect.height * orientedHeight).roundToInt().coerceIn(1, orientedHeight)
        return w to h
    }

    private fun computeInSampleSize(width: Int, height: Int, maxEdge: Int): Int {
        var sample = 1
        val largest = max(width, height)
        if (largest > maxEdge) {
            while ((largest / (sample * 2)) >= maxEdge) {
                sample *= 2
            }
        }
        return sample
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxEdge: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxEdge || largest <= 0) return bitmap
        val scale = maxEdge.toFloat() / largest.toFloat()
        val targetW = (bitmap.width * scale).roundToInt().coerceAtLeast(1)
        val targetH = (bitmap.height * scale).roundToInt().coerceAtLeast(1)
        val scaled = Bitmap.createScaledBitmap(bitmap, targetW, targetH, true)
        return scaled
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
}
