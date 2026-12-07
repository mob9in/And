package com.example.ui.editor

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateLeft
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Contrast
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.engine.ColorFilterEngine
import com.example.model.AspectRatioPreset
import com.example.model.EditState
import com.example.model.EditorTool
import com.example.model.FilterPreset
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun EditorToolTray(
    activeTool: EditorTool,
    editState: EditState,
    pendingAspectRatio: AspectRatioPreset,
    hasPendingCropChange: Boolean,
    isCropFullFrame: Boolean,
    filterThumbnail: Bitmap?,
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
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp
    ) {
        AnimatedContent(
            targetState = activeTool,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "tool_tray_transition",
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) { tool ->
            when (tool) {
                EditorTool.CROP -> CropToolPanel(
                    selectedAspect = pendingAspectRatio,
                    hasPendingCropChange = hasPendingCropChange,
                    isCropFullFrame = isCropFullFrame,
                    onSelectAspectRatio = onSelectAspectRatio,
                    onApplyCrop = onApplyCrop,
                    onResetCrop = onResetCrop
                )
                EditorTool.TRANSFORM -> TransformToolPanel(
                    rotationDegrees = editState.rotationDegrees,
                    flipHorizontal = editState.flipHorizontal,
                    flipVertical = editState.flipVertical,
                    onRotateLeft = onRotateLeft,
                    onRotateRight = onRotateRight,
                    onFlipHorizontal = onFlipHorizontal,
                    onFlipVertical = onFlipVertical
                )
                EditorTool.ADJUST -> AdjustToolPanel(
                    brightness = editState.brightness,
                    contrast = editState.contrast,
                    saturation = editState.saturation,
                    onBrightnessChange = onBrightnessChange,
                    onContrastChange = onContrastChange,
                    onSaturationChange = onSaturationChange,
                    onSliderFinished = onSliderFinished,
                    onResetBrightness = onResetBrightness,
                    onResetContrast = onResetContrast,
                    onResetSaturation = onResetSaturation
                )
                EditorTool.FILTERS -> FiltersToolPanel(
                    thumbnail = filterThumbnail,
                    selectedFilter = editState.filter,
                    intensity = editState.filterIntensity,
                    onSelectFilter = onSelectFilter,
                    onIntensityChange = onFilterIntensityChange,
                    onIntensityFinished = onSliderFinished
                )
            }
        }
    }
}

@Composable
private fun CropToolPanel(
    selectedAspect: AspectRatioPreset,
    hasPendingCropChange: Boolean,
    isCropFullFrame: Boolean,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onApplyCrop: () -> Unit,
    onResetCrop: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(AspectRatioPreset.entries) { preset ->
                val isSelected = preset == selectedAspect
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectAspectRatio(preset) },
                    label = {
                        Text(
                            text = stringResource(preset.labelRes),
                            style = MaterialTheme.typography.labelMedium
                        )
                    },
                    shape = CircleShape,
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                        selectedLabelColor = MaterialTheme.colorScheme.primary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("aspect_chip_${preset.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onResetCrop,
                enabled = !isCropFullFrame || hasPendingCropChange,
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("reset_crop_button"),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_reset_crop),
                    style = MaterialTheme.typography.labelLarge
                )
            }

            Button(
                onClick = onApplyCrop,
                enabled = hasPendingCropChange,
                modifier = Modifier
                    .weight(1.25f)
                    .height(48.dp)
                    .testTag("apply_crop_button"),
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    disabledContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                )
            ) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.action_apply_crop),
                    style = MaterialTheme.typography.labelLarge
                )
            }
        }
    }
}

@Composable
private fun TransformToolPanel(
    rotationDegrees: Int,
    flipHorizontal: Boolean,
    flipVertical: Boolean,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
    onFlipHorizontal: () -> Unit,
    onFlipVertical: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.tool_transform).uppercase(),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "${rotationDegrees}°",
                style = MaterialTheme.typography.labelMedium,
                color = if (rotationDegrees != 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            TransformActionButton(
                icon = Icons.AutoMirrored.Filled.RotateLeft,
                label = stringResource(R.string.action_rotate_left),
                isActive = false,
                onClick = onRotateLeft,
                modifier = Modifier
                    .weight(1f)
                    .testTag("rotate_left_button")
            )
            TransformActionButton(
                icon = Icons.AutoMirrored.Filled.RotateRight,
                label = stringResource(R.string.action_rotate_right),
                isActive = false,
                onClick = onRotateRight,
                modifier = Modifier
                    .weight(1f)
                    .testTag("rotate_right_button")
            )
            TransformActionButton(
                icon = Icons.Filled.Flip,
                label = stringResource(R.string.action_flip_horizontal),
                isActive = flipHorizontal,
                onClick = onFlipHorizontal,
                modifier = Modifier
                    .weight(1f)
                    .testTag("flip_horizontal_button")
            )
            TransformActionButton(
                icon = Icons.Filled.Flip,
                label = stringResource(R.string.action_flip_vertical),
                isActive = flipVertical,
                iconRotation = 90f,
                onClick = onFlipVertical,
                modifier = Modifier
                    .weight(1f)
                    .testTag("flip_vertical_button")
            )
        }
    }
}

@Composable
private fun TransformActionButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconRotation: Float = 0f
) {
    Surface(
        modifier = modifier
            .height(74.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = if (isActive) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        border = BorderStroke(
            width = 1.dp,
            color = if (isActive) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 4.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier
                    .size(22.dp)
                    .rotate(iconRotation)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                color = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun AdjustToolPanel(
    brightness: Float,
    contrast: Float,
    saturation: Float,
    onBrightnessChange: (Float) -> Unit,
    onContrastChange: (Float) -> Unit,
    onSaturationChange: (Float) -> Unit,
    onSliderFinished: () -> Unit,
    onResetBrightness: () -> Unit,
    onResetContrast: () -> Unit,
    onResetSaturation: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        ToneSliderRow(
            icon = Icons.Filled.Brightness6,
            label = stringResource(R.string.adjust_brightness),
            value = brightness,
            onValueChange = onBrightnessChange,
            onValueChangeFinished = onSliderFinished,
            onReset = onResetBrightness,
            tag = "brightness_slider"
        )
        ToneSliderRow(
            icon = Icons.Filled.Contrast,
            label = stringResource(R.string.adjust_contrast),
            value = contrast,
            onValueChange = onContrastChange,
            onValueChangeFinished = onSliderFinished,
            onReset = onResetContrast,
            tag = "contrast_slider"
        )
        ToneSliderRow(
            icon = Icons.Filled.Palette,
            label = stringResource(R.string.adjust_saturation),
            value = saturation,
            onValueChange = onSaturationChange,
            onValueChangeFinished = onSliderFinished,
            onReset = onResetSaturation,
            tag = "saturation_slider"
        )
    }
}

@Composable
private fun ToneSliderRow(
    icon: ImageVector,
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    onReset: () -> Unit,
    tag: String
) {
    val intVal = value.roundToInt()
    val formatted = when {
        intVal > 0 -> "+$intVal"
        else -> "$intVal"
    }
    val isModified = abs(intVal) > 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (isModified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.width(74.dp),
            maxLines = 1
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            onValueChangeFinished = onValueChangeFinished,
            valueRange = -100f..100f,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
            ),
            modifier = Modifier
                .weight(1f)
                .testTag(tag)
        )
        Text(
            text = formatted,
            style = MaterialTheme.typography.labelMedium,
            color = if (isModified) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.width(34.dp),
            maxLines = 1
        )
        if (isModified) {
            IconButton(
                onClick = onReset,
                modifier = Modifier.size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.adjust_reset_slider),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(32.dp))
        }
    }
}

@Composable
private fun FiltersToolPanel(
    thumbnail: Bitmap?,
    selectedFilter: FilterPreset,
    intensity: Float,
    onSelectFilter: (FilterPreset) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onIntensityFinished: () -> Unit
) {
    val thumbImageBitmap = remember(thumbnail) { thumbnail?.asImageBitmap() }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        AnimatedVisibility(visible = selectedFilter != FilterPreset.ORIGINAL) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.filter_intensity),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(64.dp)
                )
                Slider(
                    value = intensity,
                    onValueChange = onIntensityChange,
                    onValueChangeFinished = onIntensityFinished,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceContainerHighest
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .testTag("filter_intensity_slider")
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "${(intensity * 100).roundToInt()}%",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.width(40.dp)
                )
            }
        }

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.testTag("filters_row")
        ) {
            items(FilterPreset.entries) { preset ->
                val isSelected = preset == selectedFilter
                val colorFilter = remember(preset) { ColorFilterEngine.buildPresetThumbnailFilter(preset) }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .width(68.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onSelectFilter(preset) }
                        .padding(vertical = 2.dp)
                        .testTag("filter_item_${preset.name.lowercase()}")
                ) {
                    Surface(
                        modifier = Modifier.size(62.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            }
                        )
                    ) {
                        if (thumbImageBitmap != null) {
                            Image(
                                bitmap = thumbImageBitmap,
                                contentDescription = stringResource(preset.labelRes),
                                contentScale = ContentScale.Crop,
                                colorFilter = colorFilter,
                                modifier = Modifier.fillMaxSize()
                            )
                        } else {
                            Box(modifier = Modifier.fillMaxSize())
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(preset.labelRes),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal
                        ),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
