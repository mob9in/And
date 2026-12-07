package com.example.model

import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.example.R
import kotlin.math.abs

enum class EditorTool(@StringRes val labelRes: Int) {
    CROP(R.string.tool_crop),
    TRANSFORM(R.string.tool_transform),
    ADJUST(R.string.tool_adjust),
    FILTERS(R.string.tool_filters)
}

enum class AspectRatioPreset(
    @StringRes val labelRes: Int,
    val ratio: Float? // width / height, null = freeform
) {
    FREE(R.string.aspect_free, null),
    SQUARE(R.string.aspect_square, 1f),
    FOUR_THREE(R.string.aspect_4_3, 4f / 3f),
    THREE_TWO(R.string.aspect_3_2, 3f / 2f),
    SIXTEEN_NINE(R.string.aspect_16_9, 16f / 9f),
    NINE_SIXTEEN(R.string.aspect_9_16, 9f / 16f)
}

enum class FilterPreset(@StringRes val labelRes: Int) {
    ORIGINAL(R.string.filter_original),
    VIVID(R.string.filter_vivid),
    WARM(R.string.filter_warm),
    COOL(R.string.filter_cool),
    NOIR(R.string.filter_noir),
    FADE(R.string.filter_fade),
    CHROME(R.string.filter_chrome),
    CINEMA(R.string.filter_cinema),
    SEPIA(R.string.filter_sepia)
}

enum class ExportFormat(val label: String, val extension: String, val mimeType: String) {
    JPEG("JPEG", "jpg", "image/jpeg"),
    PNG("PNG", "png", "image/png")
}

data class ExportConfig(
    val format: ExportFormat = ExportFormat.JPEG,
    val quality: Int = 92
)

data class CropRectNormalized(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f
) {
    val width: Float get() = (right - left).coerceAtLeast(MIN_SIZE)
    val height: Float get() = (bottom - top).coerceAtLeast(MIN_SIZE)

    val isFullFrame: Boolean
        get() = abs(left) < EPSILON &&
            abs(top) < EPSILON &&
            abs(right - 1f) < EPSILON &&
            abs(bottom - 1f) < EPSILON

    fun clamped(): CropRectNormalized {
        val l = left.coerceIn(0f, 1f - MIN_SIZE)
        val t = top.coerceIn(0f, 1f - MIN_SIZE)
        val r = right.coerceIn(l + MIN_SIZE, 1f)
        val b = bottom.coerceIn(t + MIN_SIZE, 1f)
        return CropRectNormalized(l, t, r, b)
    }

    fun moveBy(dx: Float, dy: Float): CropRectNormalized {
        val w = right - left
        val h = bottom - top
        val newLeft = (left + dx).coerceIn(0f, 1f - w)
        val newTop = (top + dy).coerceIn(0f, 1f - h)
        return CropRectNormalized(newLeft, newTop, newLeft + w, newTop + h)
    }

    fun rotateCw90(): CropRectNormalized = CropRectNormalized(
        left = 1f - bottom,
        top = left,
        right = 1f - top,
        bottom = right
    ).clamped()

    fun rotateCcw90(): CropRectNormalized = CropRectNormalized(
        left = top,
        top = 1f - right,
        right = bottom,
        bottom = 1f - left
    ).clamped()

    fun flipHorizontal(): CropRectNormalized = CropRectNormalized(
        left = 1f - right,
        top = top,
        right = 1f - left,
        bottom = bottom
    ).clamped()

    fun flipVertical(): CropRectNormalized = CropRectNormalized(
        left = left,
        top = 1f - bottom,
        right = right,
        bottom = 1f - top
    ).clamped()

    companion object {
        const val MIN_SIZE = 0.12f
        private const val EPSILON = 0.002f
        val Full = CropRectNormalized(0f, 0f, 1f, 1f)

        fun centeredForAspect(
            targetRatio: Float,
            imageAspect: Float
        ): CropRectNormalized {
            if (imageAspect <= 0f || targetRatio <= 0f) return Full
            // Normalized ratio: (normW * imageW) / (normH * imageH) = targetRatio
            // => normW / normH = targetRatio / imageAspect
            val normRatio = targetRatio / imageAspect
            val normW: Float
            val normH: Float
            if (normRatio >= 1f) {
                normW = 1f
                normH = (1f / normRatio).coerceIn(MIN_SIZE, 1f)
            } else {
                normH = 1f
                normW = normRatio.coerceIn(MIN_SIZE, 1f)
            }
            val padX = (1f - normW) / 2f
            val padY = (1f - normH) / 2f
            return CropRectNormalized(padX, padY, padX + normW, padY + normH).clamped()
        }
    }
}

data class EditState(
    val cropRect: CropRectNormalized = CropRectNormalized.Full,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.FREE,
    val rotationDegrees: Int = 0, // 0, 90, 180, 270
    val flipHorizontal: Boolean = false,
    val flipVertical: Boolean = false,
    val brightness: Float = 0f, // -100..100
    val contrast: Float = 0f, // -100..100
    val saturation: Float = 0f, // -100..100
    val filter: FilterPreset = FilterPreset.ORIGINAL,
    val filterIntensity: Float = 1f // 0..1
) {
    val hasEdits: Boolean
        get() = !cropRect.isFullFrame ||
            rotationDegrees != 0 ||
            flipHorizontal ||
            flipVertical ||
            abs(brightness) > 0.01f ||
            abs(contrast) > 0.01f ||
            abs(saturation) > 0.01f ||
            (filter != FilterPreset.ORIGINAL && filterIntensity > 0.01f)
}

data class SamplePhoto(
    val id: String,
    @StringRes val titleRes: Int,
    @StringRes val metaRes: Int,
    @DrawableRes val drawableRes: Int
)

object StudioSamples {
    val all: List<SamplePhoto> = listOf(
        SamplePhoto(
            id = "alpine",
            titleRes = R.string.home_sample_alpine,
            metaRes = R.string.home_sample_alpine_meta,
            drawableRes = R.drawable.img_sample_alpine_1796627629906
        ),
        SamplePhoto(
            id = "street",
            titleRes = R.string.home_sample_street,
            metaRes = R.string.home_sample_street_meta,
            drawableRes = R.drawable.img_sample_street_1796627631116
        ),
        SamplePhoto(
            id = "botanical",
            titleRes = R.string.home_sample_botanical,
            metaRes = R.string.home_sample_botanical_meta,
            drawableRes = R.drawable.img_sample_botanical_1796627632393
        )
    )
}

sealed interface EditorEvent {
    data class ShowMessage(@StringRes val messageRes: Int, val isError: Boolean = false) : EditorEvent
    data class ShareImage(val uri: Uri, val mimeType: String) : EditorEvent
}

data class EditorUiState(
    val isInEditor: Boolean = false,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val sourceBitmap: Bitmap? = null,
    val orientedBitmap: Bitmap? = null,
    val filterThumbnail: Bitmap? = null,
    val activeTool: EditorTool = EditorTool.CROP,
    val editState: EditState = EditState(),
    val pendingCropRect: CropRectNormalized = CropRectNormalized.Full,
    val pendingAspectRatio: AspectRatioPreset = AspectRatioPreset.FREE,
    val isComparingOriginal: Boolean = false,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val showExportSheet: Boolean = false,
    val exportConfig: ExportConfig = ExportConfig(),
    val showDiscardDialog: Boolean = false
) {
    val hasPendingCropChange: Boolean
        get() = pendingCropRect != editState.cropRect

    val orientedWidth: Int
        get() = orientedBitmap?.width ?: sourceBitmap?.width ?: 0

    val orientedHeight: Int
        get() = orientedBitmap?.height ?: sourceBitmap?.height ?: 0
}
