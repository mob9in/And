package com.example.ui.editor

import android.graphics.Bitmap
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.Compare
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.BitmapProcessor
import com.example.engine.ColorFilterEngine
import com.example.model.AspectRatioPreset
import com.example.model.CropRectNormalized
import com.example.model.EditorTool
import com.example.model.EditorUiState
import com.example.model.ExportFormat
import com.example.model.FilterPreset
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun PhotoEditorScreen(
    uiState: EditorUiState,
    onBackClick: () -> Unit,
    onDismissDiscard: () -> Unit,
    onConfirmDiscard: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onResetAll: () -> Unit,
    onSelectTool: (EditorTool) -> Unit,
    onToggleCompare: () -> Unit,
    onUpdatePendingCrop: (CropRectNormalized) -> Unit,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onApplyCrop: () -> Unit,
    onResetCrop: () -> Unit,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onFlipVertical: () -> Unit,
    onBrightnessChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onSaturationChange: (Float) -> Unit,
    onSliderFinished: () -> Unit,
    onResetBrightness: () -> Unit,
    onResetContrast: () -> Unit,
    onResetSaturation: () -> Unit,
    onSelectFilter: (FilterPreset) -> Unit,
    onFilterIntensityChange: (Float) -> Unit,
    onOpenExportSheet: () -> Unit,
    onDismissExportSheet: () -> Unit,
    onExportFormatChange: (ExportFormat) -> Unit,
    onExportQualityChange: (Int) -> Unit,
    onSaveToGallery: () -> Unit,
    onSharePhoto: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(enabled = true) {
        if (uiState.showExportSheet) {
            onDismissExportSheet()
        } else {
            onBackClick()
        }
    }

    val colorFilter = remember(
        uiState.editState.brightness,
        uiState.editState.contrast,
        uiState.editState.saturation,
        uiState.editState.filter,
        uiState.editState.filterIntensity
    ) {
        ColorFilterEngine.buildComposeColorFilter(uiState.editState)
    }

    val (outW, outH) = remember(
        uiState.orientedWidth,
        uiState.orientedHeight,
        uiState.editState.cropRect
    ) {
        BitmapProcessor.calculateOutputDimensions(
            uiState.orientedWidth,
            uiState.orientedHeight,
            uiState.editState
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .statusBarsPadding()
        ) {
            EditorTopBar(
                canUndo = uiState.canUndo,
                canRedo = uiState.canRedo,
                canReset = uiState.editState.hasEdits || uiState.hasPendingCropChange,
                onBackClick = onBackClick,
                onUndo = onUndo,
                onRedo = onRedo,
                onResetAll = onResetAll,
                onExportClick = onOpenExportSheet
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.75.dp)

            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val isExpanded = maxWidth >= 720.dp

                if (isExpanded) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .navigationBarsPadding()
                    ) {
                        EditorCanvasStage(
                            uiState = uiState,
                            colorFilter = colorFilter,
                            onUpdatePendingCrop = onUpdatePendingCrop,
                            onToggleCompare = onToggleCompare,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        )

                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.75.dp)

                        Column(
                            modifier = Modifier
                                .width(320.dp)
                                .fillMaxHeight()
                                .background(MaterialTheme.colorScheme.surface)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.Center
                        ) {
                            EditorToolTray(
                                activeTool = uiState.activeTool,
                                editState = uiState.editState,
                                pendingAspectRatio = uiState.pendingAspectRatio,
                                hasPendingCropChange = uiState.hasPendingCropChange,
                                isCropFullFrame = uiState.editState.cropRect.isFullFrame && uiState.pendingCropRect.isFullFrame,
                                filterThumbnail = uiState.filterThumbnail,
                                onSelectAspectRatio = onSelectAspectRatio,
                                onApplyCrop = onApplyCrop,
                                onResetCrop = onResetCrop,
                                onRotateLeft = onRotateLeft,
                                onRotateRight = onRotateRight,
                                onFlipHorizontal = onFlipHorizontal,
                                onFlipVertical = onFlipVertical,
                                onBrightnessChange = onBrightnessChange,
                                onContrastChange = onContrastChange,
                                onSaturationChange = onSaturationChange,
                                onSliderFinished = onSliderFinished,
                                onResetBrightness = onResetBrightness,
                                onResetContrast = onResetContrast,
                                onResetSaturation = onResetSaturation,
                                onSelectFilter = onSelectFilter,
                                onFilterIntensityChange = onFilterIntensityChange
                            )
                        }

                        VerticalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.75.dp)

                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Spacer(modifier = Modifier.weight(1f))
                            EditorTool.entries.forEach { tool ->
                                val selected = tool == uiState.activeTool
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { onSelectTool(tool) },
                                    icon = {
                                        Icon(
                                            imageVector = toolIcon(tool),
                                            contentDescription = stringResource(tool.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tool.labelRes),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("tool_tab_${tool.name.lowercase()}")
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                } else {
                    Column(modifier = Modifier.fillMaxSize()) {
                        EditorCanvasStage(
                            uiState = uiState,
                            colorFilter = colorFilter,
                            onUpdatePendingCrop = onUpdatePendingCrop,
                            onToggleCompare = onToggleCompare,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.75.dp)

                        EditorToolTray(
                            activeTool = uiState.activeTool,
                            editState = uiState.editState,
                            pendingAspectRatio = uiState.pendingAspectRatio,
                            hasPendingCropChange = uiState.hasPendingCropChange,
                            isCropFullFrame = uiState.editState.cropRect.isFullFrame && uiState.pendingCropRect.isFullFrame,
                            filterThumbnail = uiState.filterThumbnail,
                            onSelectAspectRatio = onSelectAspectRatio,
                            onApplyCrop = onApplyCrop,
                            onResetCrop = onResetCrop,
                            onRotateLeft = onRotateLeft,
                            onRotateRight = onRotateRight,
                            onFlipHorizontal = onFlipHorizontal,
                            onFlipVertical = onFlipVertical,
                            onBrightnessChange = onBrightnessChange,
                            onContrastChange = onContrastChange,
                            onSaturationChange = onSaturationChange,
                            onSliderFinished = onSliderFinished,
                            onResetBrightness = onResetBrightness,
                            onResetContrast = onResetContrast,
                            onResetSaturation = onResetSaturation,
                            onSelectFilter = onSelectFilter,
                            onFilterIntensityChange = onFilterIntensityChange
                        )

                        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant, thickness = 0.75.dp)

                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            tonalElevation = 0.dp
                        ) {
                            EditorTool.entries.forEach { tool ->
                                val selected = tool == uiState.activeTool
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { onSelectTool(tool) },
                                    icon = {
                                        Icon(
                                            imageVector = toolIcon(tool),
                                            contentDescription = stringResource(tool.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tool.labelRes),
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("tool_tab_${tool.name.lowercase()}")
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (uiState.showExportSheet) {
        ExportBottomSheet(
            outputWidth = outW,
            outputHeight = outH,
            config = uiState.exportConfig,
            isExporting = uiState.isExporting,
            onDismiss = onDismissExportSheet,
            onFormatChange = onExportFormatChange,
            onQualityChange = onExportQualityChange,
            onSaveClick = onSaveToGallery,
            onShareClick = onSharePhoto
        )
    }

    if (uiState.showDiscardDialog) {
        AlertDialog(
            onDismissRequest = onDismissDiscard,
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            title = { Text(text = stringResource(R.string.discard_title)) },
            text = { Text(text = stringResource(R.string.discard_message)) },
            confirmButton = {
                TextButton(
                    onClick = onConfirmDiscard,
                    modifier = Modifier.testTag("discard_confirm_button")
                ) {
                    Text(
                        text = stringResource(R.string.discard_confirm),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = onDismissDiscard,
                    modifier = Modifier.testTag("discard_cancel_button")
                ) {
                    Text(text = stringResource(R.string.discard_cancel))
                }
            }
        )
    }
}

@Composable
private fun EditorTopBar(
    canUndo: Boolean,
    canRedo: Boolean,
    canReset: Boolean,
    onBackClick: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onResetAll: () -> Unit,
    onExportClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("editor_back_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = stringResource(R.string.action_back),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        IconButton(
            onClick = onUndo,
            enabled = canUndo,
            modifier = Modifier.testTag("undo_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Undo,
                contentDescription = stringResource(R.string.action_undo),
                tint = if (canUndo) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
                }
            )
        }

        IconButton(
            onClick = onRedo,
            enabled = canRedo,
            modifier = Modifier.testTag("redo_button")
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Redo,
                contentDescription = stringResource(R.string.action_redo),
                tint = if (canRedo) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
                }
            )
        }

        IconButton(
            onClick = onResetAll,
            enabled = canReset,
            modifier = Modifier.testTag("reset_all_button")
        ) {
            Icon(
                imageVector = Icons.Filled.RestartAlt,
                contentDescription = stringResource(R.string.action_reset),
                tint = if (canReset) {
                    MaterialTheme.colorScheme.onSurface
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.32f)
                }
            )
        }

        Spacer(modifier = Modifier.width(4.dp))

        Button(
            onClick = onExportClick,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ),
            modifier = Modifier
                .height(40.dp)
                .testTag("export_open_button")
        ) {
            Text(
                text = stringResource(R.string.action_export),
                style = MaterialTheme.typography.labelLarge
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
    }
}

@Composable
private fun EditorCanvasStage(
    uiState: EditorUiState,
    colorFilter: ColorFilter?,
    onUpdatePendingCrop: (CropRectNormalized) -> Unit,
    onToggleCompare: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeBitmap: Bitmap? = if (uiState.isComparingOriginal) {
        uiState.sourceBitmap
    } else {
        uiState.orientedBitmap ?: uiState.sourceBitmap
    }
    val imageBitmap = remember(activeBitmap) { activeBitmap?.asImageBitmap() }
    val showCropOverlay = uiState.activeTool == EditorTool.CROP && !uiState.isComparingOriginal

    val stagePadPx = with(LocalDensity.current) { 20.dp.toPx() }
    var stageSize by remember { mutableStateOf(IntSize.Zero) }
    val editorPhotoDescription = stringResource(R.string.cd_editor_photo)

    val cropBoundsRect = remember(stageSize, activeBitmap, showCropOverlay, uiState.editState.cropRect, stagePadPx) {
        if (stageSize.width <= 0 || stageSize.height <= 0 || activeBitmap == null) {
            Rect.Zero
        } else {
            val availW = (stageSize.width - stagePadPx * 2f).coerceAtLeast(1f)
            val availH = (stageSize.height - stagePadPx * 2f).coerceAtLeast(1f)
            val srcW: Float
            val srcH: Float
            if (showCropOverlay || uiState.isComparingOriginal) {
                srcW = activeBitmap.width.toFloat()
                srcH = activeBitmap.height.toFloat()
            } else {
                val c = uiState.editState.cropRect.clamped()
                srcW = (c.width * activeBitmap.width).coerceAtLeast(1f)
                srcH = (c.height * activeBitmap.height).coerceAtLeast(1f)
            }
            val scale = min(availW / srcW, availH / srcH)
            val drawW = srcW * scale
            val drawH = srcH * scale
            val left = (stageSize.width - drawW) / 2f
            val top = (stageSize.height - drawH) / 2f
            Rect(left, top, left + drawW, top + drawH)
        }
    }

    Box(
        modifier = modifier
            .background(MaterialTheme.colorScheme.background)
            .onSizeChanged { stageSize = it }
            .semantics { contentDescription = editorPhotoDescription }
    ) {
        if (imageBitmap != null && cropBoundsRect.width > 1f && cropBoundsRect.height > 1f) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val dstOffset = IntOffset(
                    cropBoundsRect.left.roundToInt(),
                    cropBoundsRect.top.roundToInt()
                )
                val dstSize = IntSize(
                    cropBoundsRect.width.roundToInt().coerceAtLeast(1),
                    cropBoundsRect.height.roundToInt().coerceAtLeast(1)
                )

                if (showCropOverlay || uiState.isComparingOriginal) {
                    drawImage(
                        image = imageBitmap,
                        dstOffset = dstOffset,
                        dstSize = dstSize,
                        colorFilter = if (uiState.isComparingOriginal) null else colorFilter
                    )
                } else {
                    val c = uiState.editState.cropRect.clamped()
                    val sx = (c.left * imageBitmap.width).roundToInt().coerceIn(0, imageBitmap.width - 1)
                    val sy = (c.top * imageBitmap.height).roundToInt().coerceIn(0, imageBitmap.height - 1)
                    val sw = (c.width * imageBitmap.width).roundToInt().coerceIn(1, imageBitmap.width - sx)
                    val sh = (c.height * imageBitmap.height).roundToInt().coerceIn(1, imageBitmap.height - sy)
                    drawImage(
                        image = imageBitmap,
                        srcOffset = IntOffset(sx, sy),
                        srcSize = IntSize(sw, sh),
                        dstOffset = dstOffset,
                        dstSize = dstSize,
                        colorFilter = colorFilter
                    )
                }
            }

            if (showCropOverlay) {
                CropOverlayCanvas(
                    imageBounds = cropBoundsRect,
                    cropRect = uiState.pendingCropRect,
                    lockedAspectRatio = uiState.pendingAspectRatio.ratio,
                    onCropChange = onUpdatePendingCrop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        // Top-left live dimension pill in crop mode or ORIGINAL badge when comparing
        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(
                visible = uiState.isComparingOriginal,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                ) {
                    Text(
                        text = stringResource(R.string.badge_original),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }

            AnimatedVisibility(
                visible = showCropOverlay && uiState.orientedWidth > 0,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val cw = (uiState.pendingCropRect.width * uiState.orientedWidth).roundToInt().coerceAtLeast(1)
                val ch = (uiState.pendingCropRect.height * uiState.orientedHeight).roundToInt().coerceAtLeast(1)
                Surface(
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.68f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Text(
                        text = "$cw × $ch",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
        }

        // Floating Before/After Compare toggle pill
        AnimatedVisibility(
            visible = uiState.editState.hasEdits,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(12.dp)
        ) {
            val active = uiState.isComparingOriginal
            Surface(
                shape = CircleShape,
                color = if (active) {
                    MaterialTheme.colorScheme.primary
                } else {
                    Color.Black.copy(alpha = 0.7f)
                },
                border = BorderStroke(
                    width = 1.dp,
                    color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier
                    .clip(CircleShape)
                    .clickable(onClick = onToggleCompare)
                    .testTag("compare_toggle_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Compare,
                        contentDescription = stringResource(R.string.action_compare),
                        tint = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (active) {
                            stringResource(R.string.badge_original)
                        } else {
                            stringResource(R.string.action_compare)
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onBackground
                    )
                }
            }
        }
    }
}

private fun toolIcon(tool: EditorTool): ImageVector = when (tool) {
    EditorTool.CROP -> Icons.Filled.Crop
    EditorTool.TRANSFORM -> Icons.AutoMirrored.Filled.RotateRight
    EditorTool.ADJUST -> Icons.Filled.Tune
    EditorTool.FILTERS -> Icons.Filled.AutoFixHigh
}
