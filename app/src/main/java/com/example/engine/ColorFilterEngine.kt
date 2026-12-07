package com.example.engine

import android.graphics.ColorMatrix as AndroidColorMatrix
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix as ComposeColorMatrix
import com.example.model.EditState
import com.example.model.FilterPreset

object ColorFilterEngine {

    private val identityArray = floatArrayOf(
        1f, 0f, 0f, 0f, 0f,
        0f, 1f, 0f, 0f, 0f,
        0f, 0f, 1f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    fun buildAndroidColorMatrix(editState: EditState): AndroidColorMatrix {
        val result = AndroidColorMatrix()

        // 1. Preset filter blended with identity by filterIntensity
        if (editState.filter != FilterPreset.ORIGINAL && editState.filterIntensity > 0.001f) {
            val presetValues = presetMatrixValues(editState.filter)
            val blended = blendMatrices(identityArray, presetValues, editState.filterIntensity.coerceIn(0f, 1f))
            result.postConcat(AndroidColorMatrix(blended))
        }

        // 2. Saturation (-100..100 -> 0f..2f)
        if (editState.saturation != 0f) {
            val sat = (1f + editState.saturation / 100f).coerceIn(0f, 2.2f)
            val satMatrix = AndroidColorMatrix().apply { setSaturation(sat) }
            result.postConcat(satMatrix)
        }

        // 3. Contrast (-100..100 -> 0.4f..1.8f)
        if (editState.contrast != 0f) {
            val scale = if (editState.contrast >= 0f) {
                1f + (editState.contrast / 100f) * 0.8f
            } else {
                1f + (editState.contrast / 100f) * 0.6f
            }
            val translate = (-0.5f * scale + 0.5f) * 255f
            val contrastMatrix = AndroidColorMatrix(
                floatArrayOf(
                    scale, 0f, 0f, 0f, translate,
                    0f, scale, 0f, 0f, translate,
                    0f, 0f, scale, 0f, translate,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(contrastMatrix)
        }

        // 4. Brightness (-100..100 -> -110f..110f offset)
        if (editState.brightness != 0f) {
            val offset = (editState.brightness / 100f) * 110f
            val brightnessMatrix = AndroidColorMatrix(
                floatArrayOf(
                    1f, 0f, 0f, 0f, offset,
                    0f, 1f, 0f, 0f, offset,
                    0f, 0f, 1f, 0f, offset,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            result.postConcat(brightnessMatrix)
        }

        return result
    }

    fun buildComposeColorFilter(editState: EditState): ColorFilter? {
        val isNeutral = editState.brightness == 0f &&
            editState.contrast == 0f &&
            editState.saturation == 0f &&
            (editState.filter == FilterPreset.ORIGINAL || editState.filterIntensity <= 0.001f)
        if (isNeutral) return null
        val androidMatrix = buildAndroidColorMatrix(editState)
        return ColorFilter.colorMatrix(ComposeColorMatrix(androidMatrix.array.copyOf()))
    }

    fun buildPresetThumbnailFilter(preset: FilterPreset): ColorFilter? {
        if (preset == FilterPreset.ORIGINAL) return null
        return ColorFilter.colorMatrix(ComposeColorMatrix(presetMatrixValues(preset).copyOf()))
    }

    private fun blendMatrices(base: FloatArray, target: FloatArray, t: Float): FloatArray {
        val out = FloatArray(20)
        for (i in 0 until 20) {
            out[i] = base[i] + (target[i] - base[i]) * t
        }
        return out
    }

    private fun presetMatrixValues(preset: FilterPreset): FloatArray = when (preset) {
        FilterPreset.ORIGINAL -> identityArray
        FilterPreset.VIVID -> {
            val m = AndroidColorMatrix().apply { setSaturation(1.42f) }
            val contrast = 1.12f
            val tr = (-0.5f * contrast + 0.5f) * 255f
            m.postConcat(
                AndroidColorMatrix(
                    floatArrayOf(
                        contrast, 0f, 0f, 0f, tr + 4f,
                        0f, contrast, 0f, 0f, tr + 2f,
                        0f, 0f, contrast, 0f, tr,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            m.array
        }
        FilterPreset.WARM -> floatArrayOf(
            1.14f, 0.04f, 0f, 0f, 10f,
            0f, 1.04f, 0f, 0f, 4f,
            0f, 0f, 0.86f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f
        )
        FilterPreset.COOL -> floatArrayOf(
            0.88f, 0f, 0f, 0f, -6f,
            0f, 1.01f, 0.04f, 0f, 2f,
            0f, 0.06f, 1.16f, 0f, 12f,
            0f, 0f, 0f, 1f, 0f
        )
        FilterPreset.NOIR -> floatArrayOf(
            0.34f, 0.66f, 0.14f, 0f, -20f,
            0.34f, 0.66f, 0.14f, 0f, -20f,
            0.34f, 0.66f, 0.14f, 0f, -20f,
            0f, 0f, 0f, 1f, 0f
        )
        FilterPreset.FADE -> {
            val m = AndroidColorMatrix().apply { setSaturation(0.76f) }
            m.postConcat(
                AndroidColorMatrix(
                    floatArrayOf(
                        0.88f, 0f, 0f, 0f, 26f,
                        0f, 0.88f, 0f, 0f, 24f,
                        0f, 0f, 0.85f, 0f, 28f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            m.array
        }
        FilterPreset.CHROME -> {
            val m = AndroidColorMatrix().apply { setSaturation(1.18f) }
            m.postConcat(
                AndroidColorMatrix(
                    floatArrayOf(
                        1.22f, 0f, 0f, 0f, -26f,
                        0f, 1.18f, 0f, 0f, -22f,
                        0f, 0f, 1.24f, 0f, -20f,
                        0f, 0f, 0f, 1f, 0f
                    )
                )
            )
            m.array
        }
        FilterPreset.CINEMA -> floatArrayOf(
            1.12f, 0.02f, -0.04f, 0f, 2f,
            0f, 1.02f, 0.04f, 0f, -4f,
            -0.05f, 0.08f, 1.08f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f
        )
        FilterPreset.SEPIA -> floatArrayOf(
            0.393f, 0.769f, 0.189f, 0f, 0f,
            0.349f, 0.686f, 0.168f, 0f, 0f,
            0.272f, 0.534f, 0.131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f
        )
    }
}
