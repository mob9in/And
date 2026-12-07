package com.example

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.model.EditorEvent
import com.example.ui.editor.PhotoEditorScreen
import com.example.ui.home.StudioHomeScreen
import com.example.ui.theme.FramecraftTheme
import com.example.viewmodel.EditorViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            FramecraftTheme {
                FramecraftApp()
            }
        }
    }
}

@Composable
fun FramecraftApp(
    viewModel: EditorViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            viewModel.openPhotoUri(uri)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is EditorEvent.ShowMessage -> {
                    snackbarHostState.showSnackbar(
                        message = context.getString(event.messageRes),
                        duration = SnackbarDuration.Short
                    )
                }
                is EditorEvent.ShareImage -> {
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = event.mimeType
                        putExtra(Intent.EXTRA_STREAM, event.uri)
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    val chooser = Intent.createChooser(
                        shareIntent,
                        context.getString(R.string.share_chooser_title)
                    )
                    context.startActivity(chooser)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(
            targetState = uiState.isInEditor,
            label = "screen_crossfade"
        ) { inEditor ->
            if (inEditor) {
                PhotoEditorScreen(
                    uiState = uiState,
                    onBackClick = viewModel::requestNavigateHome,
                    onDismissDiscard = viewModel::dismissDiscardDialog,
                    onConfirmDiscard = viewModel::confirmDiscardAndGoHome,
                    onUndo = viewModel::undo,
                    onRedo = viewModel::redo,
                    onResetAll = viewModel::resetAllEdits,
                    onSelectTool = viewModel::selectTool,
                    onToggleCompare = viewModel::toggleComparingOriginal,
                    onUpdatePendingCrop = viewModel::updatePendingCrop,
                    onSelectAspectRatio = viewModel::selectAspectRatio,
                    onApplyCrop = viewModel::applyPendingCrop,
                    onResetCrop = viewModel::resetPendingCrop,
                    onRotateLeft = viewModel::rotateLeft,
                    onRotateRight = viewModel::rotateRight,
                    onFlipHorizontal = viewModel::flipHorizontal,
                    onFlipVertical = viewModel::flipVertical,
                    onBrightnessChange = viewModel::onBrightnessChange,
                    onContrastChange = viewModel::onContrastChange,
                    onSaturationChange = viewModel::onSaturationChange,
                    onSliderFinished = viewModel::onSliderChangeFinished,
                    onResetBrightness = viewModel::resetBrightness,
                    onResetContrast = viewModel::resetContrast,
                    onResetSaturation = viewModel::resetSaturation,
                    onSelectFilter = viewModel::selectFilter,
                    onFilterIntensityChange = viewModel::onFilterIntensityChange,
                    onOpenExportSheet = viewModel::openExportSheet,
                    onDismissExportSheet = viewModel::dismissExportSheet,
                    onExportFormatChange = viewModel::setExportFormat,
                    onExportQualityChange = viewModel::setExportQuality,
                    onSaveToGallery = viewModel::saveToGallery,
                    onSharePhoto = viewModel::sharePhoto
                )
            } else {
                StudioHomeScreen(
                    isLoading = uiState.isLoading,
                    onOpenPhotoClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onSampleSelected = { sample ->
                        viewModel.openSampleDrawable(sample.drawableRes)
                    }
                )
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) { data ->
            Snackbar(
                snackbarData = data,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurface,
                actionColor = MaterialTheme.colorScheme.primary
            )
        }
    }
}
