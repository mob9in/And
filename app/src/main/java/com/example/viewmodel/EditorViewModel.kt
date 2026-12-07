package com.example.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.DrawableRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.R
import com.example.data.MediaExporter
import com.example.engine.BitmapProcessor
import com.example.model.AspectRatioPreset
import com.example.model.CropRectNormalized
import com.example.model.EditState
import com.example.model.EditorEvent
import com.example.model.EditorTool
import com.example.model.EditorUiState
import com.example.model.ExportFormat
import com.example.model.FilterPreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val _uiState = MutableStateFlow(EditorUiState())
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<EditorEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<EditorEvent> = _events.asSharedFlow()

    private val undoStack = ArrayDeque<EditState>()
    private val redoStack = ArrayDeque<EditState>()
    private var sliderDragStartState: EditState? = null

    fun openPhotoUri(uri: Uri) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val loaded = withContext(Dispatchers.IO) {
                BitmapProcessor.loadFromUri(getApplication(), uri)
            }
            if (loaded != null) {
                enterEditorWithBitmap(loaded)
            } else {
                _uiState.update { it.copy(isLoading = false) }
                _events.tryEmit(EditorEvent.ShowMessage(R.string.load_error, isError = true))
            }
        }
    }

    fun openSampleDrawable(@DrawableRes resId: Int) {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            val loaded = withContext(Dispatchers.IO) {
                BitmapProcessor.loadFromDrawable(getApplication(), resId)
            }
            if (loaded != null) {
                enterEditorWithBitmap(loaded)
            } else {
                _uiState.update { it.copy(isLoading = false) }
                _events.tryEmit(EditorEvent.ShowMessage(R.string.load_error, isError = true))
            }
        }
    }

    private suspend fun enterEditorWithBitmap(bitmap: Bitmap) {
        val thumb = withContext(Dispatchers.Default) {
            BitmapProcessor.createThumbnail(bitmap)
        }
        undoStack.clear()
        redoStack.clear()
        sliderDragStartState = null
        val fresh = EditState()
        _uiState.value = EditorUiState(
            isInEditor = true,
            isLoading = false,
            sourceBitmap = bitmap,
            orientedBitmap = bitmap,
            filterThumbnail = thumb,
            activeTool = EditorTool.CROP,
            editState = fresh,
            pendingCropRect = fresh.cropRect,
            pendingAspectRatio = fresh.aspectRatio
        )
    }

    fun requestNavigateHome() {
        val state = _uiState.value
        if (state.editState.hasEdits || state.hasPendingCropChange) {
            _uiState.update { it.copy(showDiscardDialog = true) }
        } else {
            confirmDiscardAndGoHome()
        }
    }

    fun dismissDiscardDialog() {
        _uiState.update { it.copy(showDiscardDialog = false) }
    }

    fun confirmDiscardAndGoHome() {
        undoStack.clear()
        redoStack.clear()
        sliderDragStartState = null
        _uiState.value = EditorUiState(isInEditor = false)
    }

    fun selectTool(tool: EditorTool) {
        _uiState.update { state ->
            state.copy(
                activeTool = tool,
                isComparingOriginal = false,
                pendingCropRect = if (tool == EditorTool.CROP) state.editState.cropRect else state.editState.cropRect,
                pendingAspectRatio = if (tool == EditorTool.CROP) state.editState.aspectRatio else state.editState.aspectRatio
            )
        }
    }

    fun setComparingOriginal(comparing: Boolean) {
        _uiState.update { it.copy(isComparingOriginal = comparing) }
    }

    fun toggleComparingOriginal() {
        _uiState.update { it.copy(isComparingOriginal = !it.isComparingOriginal) }
    }

    // ---- Crop ----

    fun updatePendingCrop(rect: CropRectNormalized) {
        _uiState.update { it.copy(pendingCropRect = rect.clamped()) }
    }

    fun selectAspectRatio(preset: AspectRatioPreset) {
        val state = _uiState.value
        val ratio = preset.ratio
        if (ratio == null) {
            _uiState.update { it.copy(pendingAspectRatio = preset) }
            return
        }
        val imgW = state.orientedWidth.coerceAtLeast(1).toFloat()
        val imgH = state.orientedHeight.coerceAtLeast(1).toFloat()
        val centered = CropRectNormalized.centeredForAspect(ratio, imgW / imgH)
        _uiState.update {
            it.copy(
                pendingAspectRatio = preset,
                pendingCropRect = centered
            )
        }
    }

    fun applyPendingCrop() {
        val state = _uiState.value
        val next = state.editState.copy(
            cropRect = state.pendingCropRect.clamped(),
            aspectRatio = state.pendingAspectRatio
        )
        if (next != state.editState) {
            commitEdit(next)
        }
    }

    fun resetPendingCrop() {
        val state = _uiState.value
        _uiState.update {
            it.copy(
                pendingCropRect = CropRectNormalized.Full,
                pendingAspectRatio = AspectRatioPreset.FREE
            )
        }
        if (!state.editState.cropRect.isFullFrame || state.editState.aspectRatio != AspectRatioPreset.FREE) {
            commitEdit(
                state.editState.copy(
                    cropRect = CropRectNormalized.Full,
                    aspectRatio = AspectRatioPreset.FREE
                )
            )
        }
    }

    // ---- Transform ----

    fun rotateLeft() {
        val current = _uiState.value.editState
        val next = current.copy(
            rotationDegrees = (current.rotationDegrees + 270) % 360,
            cropRect = current.cropRect.rotateCcw90()
        )
        commitEdit(next, updateOrientation = true)
    }

    fun rotateRight() {
        val current = _uiState.value.editState
        val next = current.copy(
            rotationDegrees = (current.rotationDegrees + 90) % 360,
            cropRect = current.cropRect.rotateCw90()
        )
        commitEdit(next, updateOrientation = true)
    }

    fun flipHorizontal() {
        val current = _uiState.value.editState
        val next = current.copy(
            flipHorizontal = !current.flipHorizontal,
            cropRect = current.cropRect.flipHorizontal()
        )
        commitEdit(next, updateOrientation = true)
    }

    fun flipVertical() {
        val current = _uiState.value.editState
        val next = current.copy(
            flipVertical = !current.flipVertical,
            cropRect = current.cropRect.flipVertical()
        )
        commitEdit(next, updateOrientation = true)
    }

    // ---- Adjustments ----

    fun onBrightnessChange(value: Float) {
        updateSliderLive { it.copy(brightness = value.coerceIn(-100f, 100f)) }
    }

    fun onContrastChange(value: Float) {
        updateSliderLive { it.copy(contrast = value.coerceIn(-100f, 100f)) }
    }

    fun onSaturationChange(value: Float) {
        updateSliderLive { it.copy(saturation = value.coerceIn(-100f, 100f)) }
    }

    fun onSliderChangeFinished() {
        val start = sliderDragStartState ?: return
        sliderDragStartState = null
        val current = _uiState.value.editState
        if (current != start) {
            pushUndo(start)
            redoStack.clear()
            syncHistoryFlags()
        }
    }

    fun resetBrightness() {
        val cur = _uiState.value.editState
        if (cur.brightness != 0f) commitEdit(cur.copy(brightness = 0f))
    }

    fun resetContrast() {
        val cur = _uiState.value.editState
        if (cur.contrast != 0f) commitEdit(cur.copy(contrast = 0f))
    }

    fun resetSaturation() {
        val cur = _uiState.value.editState
        if (cur.saturation != 0f) commitEdit(cur.copy(saturation = 0f))
    }

    // ---- Filters ----

    fun selectFilter(preset: FilterPreset) {
        val cur = _uiState.value.editState
        if (cur.filter == preset) return
        val next = cur.copy(
            filter = preset,
            filterIntensity = if (preset == FilterPreset.ORIGINAL) 1f else cur.filterIntensity.takeIf { it > 0.05f } ?: 1f
        )
        commitEdit(next)
    }

    fun onFilterIntensityChange(value: Float) {
        updateSliderLive { it.copy(filterIntensity = value.coerceIn(0f, 1f)) }
    }

    // ---- Undo / Redo / Reset ----

    fun undo() {
        val previous = undoStack.removeLastOrNull() ?: return
        val current = _uiState.value.editState
        redoStack.addLast(current)
        val orientationChanged = orientationDiffers(current, previous)
        applyStateWithoutPushing(previous, updateOrientation = orientationChanged)
    }

    fun redo() {
        val next = redoStack.removeLastOrNull() ?: return
        val current = _uiState.value.editState
        undoStack.addLast(current)
        val orientationChanged = orientationDiffers(current, next)
        applyStateWithoutPushing(next, updateOrientation = orientationChanged)
    }

    fun resetAllEdits() {
        val cur = _uiState.value.editState
        val fresh = EditState()
        if (cur == fresh && !_uiState.value.hasPendingCropChange) return
        commitEdit(fresh, updateOrientation = orientationDiffers(cur, fresh))
    }

    // ---- Export & Share ----

    fun openExportSheet() {
        // Auto-apply any pending crop when exporting if user adjusted the frame
        if (_uiState.value.activeTool == EditorTool.CROP && _uiState.value.hasPendingCropChange) {
            applyPendingCrop()
        }
        _uiState.update { it.copy(showExportSheet = true, isComparingOriginal = false) }
    }

    fun dismissExportSheet() {
        if (!_uiState.value.isExporting) {
            _uiState.update { it.copy(showExportSheet = false) }
        }
    }

    fun setExportFormat(format: ExportFormat) {
        _uiState.update { it.copy(exportConfig = it.exportConfig.copy(format = format)) }
    }

    fun setExportQuality(quality: Int) {
        _uiState.update {
            it.copy(exportConfig = it.exportConfig.copy(quality = quality.coerceIn(50, 100)))
        }
    }

    fun saveToGallery() {
        val state = _uiState.value
        val source = state.sourceBitmap ?: return
        if (state.isExporting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val success = withContext(Dispatchers.Default) {
                val rendered = BitmapProcessor.renderFinalBitmap(source, state.editState)
                try {
                    withContext(Dispatchers.IO) {
                        MediaExporter.saveToGallery(getApplication(), rendered, state.exportConfig)
                    }
                } finally {
                    if (rendered !== source) rendered.recycle()
                }
            }
            _uiState.update { it.copy(isExporting = false, showExportSheet = !success) }
            _events.tryEmit(
                EditorEvent.ShowMessage(
                    messageRes = if (success) R.string.export_success else R.string.export_error,
                    isError = !success
                )
            )
        }
    }

    fun sharePhoto() {
        val state = _uiState.value
        val source = state.sourceBitmap ?: return
        if (state.isExporting) return

        viewModelScope.launch {
            _uiState.update { it.copy(isExporting = true) }
            val uri = withContext(Dispatchers.Default) {
                val rendered = BitmapProcessor.renderFinalBitmap(source, state.editState)
                try {
                    withContext(Dispatchers.IO) {
                        MediaExporter.prepareShareUri(getApplication(), rendered, state.exportConfig)
                    }
                } finally {
                    if (rendered !== source) rendered.recycle()
                }
            }
            _uiState.update { it.copy(isExporting = false, showExportSheet = false) }
            if (uri != null) {
                _events.tryEmit(EditorEvent.ShareImage(uri, state.exportConfig.format.mimeType))
            } else {
                _events.tryEmit(EditorEvent.ShowMessage(R.string.share_error, isError = true))
            }
        }
    }

    // ---- Internal helpers ----

    private fun updateSliderLive(transform: (EditState) -> EditState) {
        if (sliderDragStartState == null) {
            sliderDragStartState = _uiState.value.editState
        }
        _uiState.update { state ->
            state.copy(
                editState = transform(state.editState),
                isComparingOriginal = false
            )
        }
    }

    private fun commitEdit(next: EditState, updateOrientation: Boolean = false) {
        pushUndo(_uiState.value.editState)
        redoStack.clear()
        applyStateWithoutPushing(next, updateOrientation)
    }

    private fun applyStateWithoutPushing(next: EditState, updateOrientation: Boolean) {
        _uiState.update { state ->
            state.copy(
                editState = next,
                pendingCropRect = next.cropRect,
                pendingAspectRatio = next.aspectRatio,
                isComparingOriginal = false,
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
        if (updateOrientation) {
            val source = _uiState.value.sourceBitmap ?: return
            viewModelScope.launch {
                val oriented = withContext(Dispatchers.Default) {
                    BitmapProcessor.renderOriented(
                        source = source,
                        rotationDegrees = next.rotationDegrees,
                        flipHorizontal = next.flipHorizontal,
                        flipVertical = next.flipVertical
                    )
                }
                _uiState.update { it.copy(orientedBitmap = oriented) }
            }
        }
    }

    private fun pushUndo(snapshot: EditState) {
        if (undoStack.size >= MAX_HISTORY) {
            undoStack.removeFirst()
        }
        undoStack.addLast(snapshot)
    }

    private fun syncHistoryFlags() {
        _uiState.update {
            it.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = redoStack.isNotEmpty()
            )
        }
    }

    private fun orientationDiffers(a: EditState, b: EditState): Boolean {
        return a.rotationDegrees != b.rotationDegrees ||
            a.flipHorizontal != b.flipHorizontal ||
            a.flipVertical != b.flipVertical
    }

    companion object {
        private const val MAX_HISTORY = 30
    }
}
