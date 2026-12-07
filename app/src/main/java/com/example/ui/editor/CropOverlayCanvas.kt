package com.example.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.model.CropRectNormalized
import com.example.ui.theme.CropScrim
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

private enum class CropHandle {
    NONE,
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    MOVE
}

@Composable
fun CropOverlayCanvas(
    imageBounds: Rect,
    cropRect: CropRectNormalized,
    lockedAspectRatio: Float?, // real pixel width / height, null = freeform
    onCropChange: (CropRectNormalized) -> Unit,
    modifier: Modifier = Modifier
) {
    val accentColor = MaterialTheme.colorScheme.primary
    val handleHitRadiusPx = with(LocalDensity.current) { 30.dp.toPx() }
    val latestBounds by rememberUpdatedState(imageBounds)
    val latestCrop by rememberUpdatedState(cropRect)
    val latestAspect by rememberUpdatedState(lockedAspectRatio)
    val latestOnChange by rememberUpdatedState(onCropChange)

    var activeHandle by remember { mutableStateOf(CropHandle.NONE) }

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .testTag("crop_overlay_canvas")
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { startOffset ->
                        val bounds = latestBounds
                        if (bounds.width <= 1f || bounds.height <= 1f) {
                            activeHandle = CropHandle.NONE
                            return@detectDragGestures
                        }
                        val pxRect = toPixelRect(latestCrop, bounds)
                        activeHandle = detectHitHandle(startOffset, pxRect, handleHitRadiusPx)
                    },
                    onDragEnd = { activeHandle = CropHandle.NONE },
                    onDragCancel = { activeHandle = CropHandle.NONE },
                    onDrag = { change, dragAmount ->
                        val handle = activeHandle
                        val bounds = latestBounds
                        if (handle == CropHandle.NONE || bounds.width <= 1f || bounds.height <= 1f) {
                            return@detectDragGestures
                        }
                        change.consume()
                        val dx = dragAmount.x / bounds.width
                        val dy = dragAmount.y / bounds.height
                        val imageAspect = bounds.width / bounds.height
                        val updated = applyDrag(
                            rect = latestCrop,
                            handle = handle,
                            dx = dx,
                            dy = dy,
                            lockedAspectRatio = latestAspect,
                            imageAspect = imageAspect
                        )
                        latestOnChange(updated)
                    }
                )
            }
    ) {
        if (imageBounds.width <= 1f || imageBounds.height <= 1f) return@Canvas
        val r = toPixelRect(cropRect, imageBounds)

        // Outer dimmed scrim around the active crop rectangle (within canvas)
        drawRect(
            color = CropScrim,
            topLeft = Offset(0f, 0f),
            size = Size(size.width, r.top.coerceAtLeast(0f))
        )
        drawRect(
            color = CropScrim,
            topLeft = Offset(0f, r.bottom),
            size = Size(size.width, (size.height - r.bottom).coerceAtLeast(0f))
        )
        drawRect(
            color = CropScrim,
            topLeft = Offset(0f, r.top),
            size = Size(r.left.coerceAtLeast(0f), r.height)
        )
        drawRect(
            color = CropScrim,
            topLeft = Offset(r.right, r.top),
            size = Size((size.width - r.right).coerceAtLeast(0f), r.height)
        )

        // Rule-of-thirds gridlines
        val isDragging = activeHandle != CropHandle.NONE
        val gridAlpha = if (isDragging) 0.6f else 0.34f
        val gridColor = Color.White.copy(alpha = gridAlpha)
        val gridStroke = 0.85.dp.toPx()

        val thirdW = r.width / 3f
        val thirdH = r.height / 3f
        drawLine(gridColor, Offset(r.left + thirdW, r.top), Offset(r.left + thirdW, r.bottom), gridStroke)
        drawLine(gridColor, Offset(r.left + thirdW * 2f, r.top), Offset(r.left + thirdW * 2f, r.bottom), gridStroke)
        drawLine(gridColor, Offset(r.left, r.top + thirdH), Offset(r.right, r.top + thirdH), gridStroke)
        drawLine(gridColor, Offset(r.left, r.top + thirdH * 2f), Offset(r.right, r.top + thirdH * 2f), gridStroke)

        // Crisp outer white hairline
        drawRect(
            color = Color.White.copy(alpha = 0.92f),
            topLeft = Offset(r.left, r.top),
            size = Size(r.width, r.height),
            style = Stroke(width = 1.25.dp.toPx())
        )

        // Precision warm amber L-brackets at corners
        val arm = min(22.dp.toPx(), min(r.width, r.height) * 0.35f)
        val cornerStroke = 3.5.dp.toPx()

        // Top-left
        drawLine(accentColor, Offset(r.left, r.top + arm), Offset(r.left, r.top), cornerStroke, StrokeCap.Square)
        drawLine(accentColor, Offset(r.left, r.top), Offset(r.left + arm, r.top), cornerStroke, StrokeCap.Square)
        // Top-right
        drawLine(accentColor, Offset(r.right - arm, r.top), Offset(r.right, r.top), cornerStroke, StrokeCap.Square)
        drawLine(accentColor, Offset(r.right, r.top), Offset(r.right, r.top + arm), cornerStroke, StrokeCap.Square)
        // Bottom-left
        drawLine(accentColor, Offset(r.left, r.bottom - arm), Offset(r.left, r.bottom), cornerStroke, StrokeCap.Square)
        drawLine(accentColor, Offset(r.left, r.bottom), Offset(r.left + arm, r.bottom), cornerStroke, StrokeCap.Square)
        // Bottom-right
        drawLine(accentColor, Offset(r.right - arm, r.bottom), Offset(r.right, r.bottom), cornerStroke, StrokeCap.Square)
        drawLine(accentColor, Offset(r.right, r.bottom - arm), Offset(r.right, r.bottom), cornerStroke, StrokeCap.Square)

        // Subtle edge midpoint pills
        val edgeBar = min(18.dp.toPx(), min(r.width, r.height) * 0.22f)
        val edgeStroke = 2.6.dp.toPx()
        val midX = (r.left + r.right) / 2f
        val midY = (r.top + r.bottom) / 2f
        drawLine(Color.White, Offset(midX - edgeBar / 2f, r.top), Offset(midX + edgeBar / 2f, r.top), edgeStroke, StrokeCap.Round)
        drawLine(Color.White, Offset(midX - edgeBar / 2f, r.bottom), Offset(midX + edgeBar / 2f, r.bottom), edgeStroke, StrokeCap.Round)
        drawLine(Color.White, Offset(r.left, midY - edgeBar / 2f), Offset(r.left, midY + edgeBar / 2f), edgeStroke, StrokeCap.Round)
        drawLine(Color.White, Offset(r.right, midY - edgeBar / 2f), Offset(r.right, midY + edgeBar / 2f), edgeStroke, StrokeCap.Round)
    }
}

private fun toPixelRect(norm: CropRectNormalized, bounds: Rect): Rect = Rect(
    left = bounds.left + norm.left * bounds.width,
    top = bounds.top + norm.top * bounds.height,
    right = bounds.left + norm.right * bounds.width,
    bottom = bounds.top + norm.bottom * bounds.height
)

private fun detectHitHandle(point: Offset, r: Rect, radius: Float): CropHandle {
    val corners = listOf(
        CropHandle.TOP_LEFT to Offset(r.left, r.top),
        CropHandle.TOP_RIGHT to Offset(r.right, r.top),
        CropHandle.BOTTOM_LEFT to Offset(r.left, r.bottom),
        CropHandle.BOTTOM_RIGHT to Offset(r.right, r.bottom)
    )
    val nearestCorner = corners.minByOrNull { (_, c) -> hypot(point.x - c.x, point.y - c.y) }
    if (nearestCorner != null && hypot(point.x - nearestCorner.second.x, point.y - nearestCorner.second.y) <= radius) {
        return nearestCorner.first
    }

    val edgePad = radius * 0.85f
    if (abs(point.x - r.left) <= edgePad && point.y in (r.top - edgePad)..(r.bottom + edgePad)) {
        return CropHandle.LEFT
    }
    if (abs(point.x - r.right) <= edgePad && point.y in (r.top - edgePad)..(r.bottom + edgePad)) {
        return CropHandle.RIGHT
    }
    if (abs(point.y - r.top) <= edgePad && point.x in (r.left - edgePad)..(r.right + edgePad)) {
        return CropHandle.TOP
    }
    if (abs(point.y - r.bottom) <= edgePad && point.x in (r.left - edgePad)..(r.right + edgePad)) {
        return CropHandle.BOTTOM
    }
    if (point.x in r.left..r.right && point.y in r.top..r.bottom) {
        return CropHandle.MOVE
    }
    return CropHandle.NONE
}

private fun applyDrag(
    rect: CropRectNormalized,
    handle: CropHandle,
    dx: Float,
    dy: Float,
    lockedAspectRatio: Float?,
    imageAspect: Float
): CropRectNormalized {
    val minSize = CropRectNormalized.MIN_SIZE
    if (handle == CropHandle.MOVE) {
        return rect.moveBy(dx, dy)
    }

    if (lockedAspectRatio == null || imageAspect <= 0f) {
        var l = rect.left
        var t = rect.top
        var r = rect.right
        var b = rect.bottom
        when (handle) {
            CropHandle.TOP_LEFT -> {
                l = (l + dx).coerceIn(0f, r - minSize)
                t = (t + dy).coerceIn(0f, b - minSize)
            }
            CropHandle.TOP_RIGHT -> {
                r = (r + dx).coerceIn(l + minSize, 1f)
                t = (t + dy).coerceIn(0f, b - minSize)
            }
            CropHandle.BOTTOM_LEFT -> {
                l = (l + dx).coerceIn(0f, r - minSize)
                b = (b + dy).coerceIn(t + minSize, 1f)
            }
            CropHandle.BOTTOM_RIGHT -> {
                r = (r + dx).coerceIn(l + minSize, 1f)
                b = (b + dy).coerceIn(t + minSize, 1f)
            }
            CropHandle.LEFT -> l = (l + dx).coerceIn(0f, r - minSize)
            CropHandle.RIGHT -> r = (r + dx).coerceIn(l + minSize, 1f)
            CropHandle.TOP -> t = (t + dy).coerceIn(0f, b - minSize)
            CropHandle.BOTTOM -> b = (b + dy).coerceIn(t + minSize, 1f)
            else -> Unit
        }
        return CropRectNormalized(l, t, r, b).clamped()
    }

    // Locked aspect ratio in normalized space: normW / normH = normRatio
    val normRatio = lockedAspectRatio / imageAspect
    val minW = max(minSize, minSize * normRatio)
    val minH = minW / normRatio

    fun clampSize(targetW: Float, maxW: Float, maxH: Float): Pair<Float, Float> {
        val allowedMaxW = min(maxW, maxH * normRatio)
        val w = targetW.coerceIn(min(minW, allowedMaxW), allowedMaxW)
        val h = (w / normRatio).coerceIn(min(minH, maxH), maxH)
        return w to h
    }

    return when (handle) {
        CropHandle.BOTTOM_RIGHT, CropHandle.RIGHT -> {
            val proposedW = if (handle == CropHandle.RIGHT || abs(dx) >= abs(dy)) {
                (rect.right + dx) - rect.left
            } else {
                ((rect.bottom + dy) - rect.top) * normRatio
            }
            val (w, h) = clampSize(proposedW, 1f - rect.left, 1f - rect.top)
            CropRectNormalized(rect.left, rect.top, rect.left + w, rect.top + h)
        }
        CropHandle.BOTTOM_LEFT -> {
            val proposedW = if (abs(dx) >= abs(dy)) {
                rect.right - (rect.left + dx)
            } else {
                ((rect.bottom + dy) - rect.top) * normRatio
            }
            val (w, h) = clampSize(proposedW, rect.right, 1f - rect.top)
            CropRectNormalized(rect.right - w, rect.top, rect.right, rect.top + h)
        }
        CropHandle.TOP_RIGHT -> {
            val proposedW = if (abs(dx) >= abs(dy)) {
                (rect.right + dx) - rect.left
            } else {
                (rect.bottom - (rect.top + dy)) * normRatio
            }
            val (w, h) = clampSize(proposedW, 1f - rect.left, rect.bottom)
            CropRectNormalized(rect.left, rect.bottom - h, rect.left + w, rect.bottom)
        }
        CropHandle.TOP_LEFT, CropHandle.LEFT -> {
            val proposedW = if (handle == CropHandle.LEFT || abs(dx) >= abs(dy)) {
                rect.right - (rect.left + dx)
            } else {
                (rect.bottom - (rect.top + dy)) * normRatio
            }
            val (w, h) = clampSize(proposedW, rect.right, rect.bottom)
            CropRectNormalized(rect.right - w, rect.bottom - h, rect.right, rect.bottom)
        }
        CropHandle.TOP -> {
            val proposedW = (rect.bottom - (rect.top + dy)) * normRatio
            val cx = (rect.left + rect.right) / 2f
            val maxW = min(cx, 1f - cx) * 2f
            val (w, h) = clampSize(proposedW, maxW, rect.bottom)
            CropRectNormalized(cx - w / 2f, rect.bottom - h, cx + w / 2f, rect.bottom)
        }
        CropHandle.BOTTOM -> {
            val proposedW = ((rect.bottom + dy) - rect.top) * normRatio
            val cx = (rect.left + rect.right) / 2f
            val maxW = min(cx, 1f - cx) * 2f
            val (w, h) = clampSize(proposedW, maxW, 1f - rect.top)
            CropRectNormalized(cx - w / 2f, rect.top, cx + w / 2f, rect.top + h)
        }
        else -> rect
    }.clamped()
}
