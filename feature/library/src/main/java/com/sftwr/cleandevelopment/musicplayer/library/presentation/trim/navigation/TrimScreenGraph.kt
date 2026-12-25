package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.navigation

import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.ui.TrimScreen
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.viewmodel.TrimUiEvent
import com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.viewmodel.TrimViewModel
import com.sftwr.cleandevelopment.musicplayer.model.Screen

fun NavGraphBuilder.trimScreenGraph(
    onBackClick: () -> Unit
) {
    composable<Screen.TrimScreen> { backStackEntry ->
        val context = LocalContext.current
        val screenArgs = backStackEntry.toRoute<Screen.TrimScreen>()
        val songId = screenArgs.songId

        val viewModel: TrimViewModel = hiltViewModel()
        val state by viewModel.uiState.collectAsStateWithLifecycle()

        val lifecycleOwner = LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    viewModel.checkPendingRingtoneOnResume(context)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        LaunchedEffect(key1 = songId) {
            if (songId != -1L) {
                viewModel.loadTrackDetails(songId)
            }
        }

        LaunchedEffect(key1 = true) {
            viewModel.uiEvent.collect { event ->
                when (event) {
                    is TrimUiEvent.ShowToast -> {
                        Toast.makeText(context, event.message, Toast.LENGTH_SHORT).show()
                    }
                    is TrimUiEvent.ShareAudio -> {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "audio/*"
                            putExtra(Intent.EXTRA_STREAM, Uri.parse(event.uri))
                            putExtra(Intent.EXTRA_SUBJECT, event.title)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Trimmed Audio"))
                    }
                    is TrimUiEvent.NavigateBack -> onBackClick()
                    is TrimUiEvent.RequestWriteSettingsPermission -> {
                        Toast.makeText(context, "Please allow Modify System Settings to set ringtone", Toast.LENGTH_LONG).show()
                        try {
                            val intent = Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS).apply {
                                data = Uri.parse("package:${context.packageName}")
                            }
                            context.startActivity(intent)
                        } catch (e: Exception) {
                            val intent = Intent(android.provider.Settings.ACTION_MANAGE_WRITE_SETTINGS)
                            context.startActivity(intent)
                        }
                    }
                }
            }
        }

        TrimScreen(
            state = state,
            onBackClick = onBackClick,
            onSaveClick = viewModel::onOpenSaveDialog,
            onStartMsChanged = viewModel::onStartMsChanged,
            onEndMsChanged = viewModel::onEndMsChanged,
            onAdjustStartMs = viewModel::adjustStartMs,
            onAdjustEndMs = viewModel::adjustEndMs,
            onSnapStartToCurrent = viewModel::setStartToCurrentPosition,
            onSnapEndToCurrent = viewModel::setEndToCurrentPosition,
            onPlaySelection = viewModel::playSelection,
            onResetRange = viewModel::resetTrimRange,
            onTogglePlayPausePreview = viewModel::togglePlayPausePreview,
            onStepBack1s = viewModel::stepBack1s,
            onStepForward1s = viewModel::stepForward1s,
            onSeekPreviewTo = viewModel::seekPreviewTo,
            onToggleLooping = viewModel::toggleLooping,
            onZoomIn = viewModel::zoomIn,
            onZoomOut = viewModel::zoomOut,
            onScrollChanged = viewModel::updateScrollOffset,
            onSaveOptionSelected = viewModel::onSaveOptionSelected,
            onCustomFileNameChanged = viewModel::onCustomFileNameChanged,
            onConfirmSave = viewModel::saveTrimmedAudio,
            onCloseSaveDialog = viewModel::onCloseSaveDialog
        )
    }
}
