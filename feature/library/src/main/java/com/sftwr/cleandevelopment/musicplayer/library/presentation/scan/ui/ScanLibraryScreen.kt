package com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.*
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.viewmodel.ScanLibraryEvent
import com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.viewmodel.ScanLibraryUiState
import com.sftwr.cleandevelopment.musicplayer.library.presentation.scan.viewmodel.ScanLibraryViewModel
import java.io.File
import java.net.URLDecoder

/**
 * Full-screen Scan Library screen matching design specifications, custom radar Canvas,
 * state-driven middle area, and stadium pill action button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScanLibraryScreen(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ScanLibraryViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalColorPalette.current
    val context = LocalContext.current

    val folderPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        uri?.let {
            try {
                context.contentResolver.takePersistableUriPermission(
                    it,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (e: Exception) {
                e.printStackTrace()
            }
            val resolvedPath = resolveFolderPathFromUri(it)
            viewModel.onEvent(ScanLibraryEvent.OnFolderSelected(resolvedPath))
        }
    }

    val requiredPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            viewModel.onEvent(ScanLibraryEvent.StartScan)
        }
    }

    val handleBackPress = {
        if (uiState.isScanning || uiState.isSaving) {
            viewModel.onEvent(ScanLibraryEvent.ToggleCancelConfirmDialog(true))
        } else {
            onBackClick()
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.primaryBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. Top App Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = handleBackPress) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back),
                        tint = Color.White
                    )
                }

                Text(
                    text = stringResource(R.string.scan_library_title),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )

                if (!uiState.isScanning && !uiState.isSaving) {
                    IconButton(onClick = { folderPickerLauncher.launch(null) }) {
                        Icon(
                            imageVector = Icons.Outlined.Folder,
                            contentDescription = stringResource(R.string.browse_and_add_folder),
                            tint = palette.accent
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(48.dp))
                }
            }

            // 2. Upper-Middle Radar Graphic & Statistics Row
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.padding(top = 8.dp)
            ) {
                ScanRadarCanvas(
                    isScanning = uiState.isScanning || uiState.isSaving,
                    accentColor = palette.accent,
                    modifier = Modifier
                        .fillMaxWidth(0.84f)
                        .aspectRatio(1f)
                )

                // Single-line library statistics row
                Text(
                    text = stringResource(
                        R.string.scan_library_stats,
                        uiState.songCount,
                        uiState.albumCount,
                        uiState.artistCount
                    ),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 3. Middle Section (State-Driven Content)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(horizontal = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                when {
                    uiState.isScanning -> {
                        // State B: Scanning (In Progress)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = if (uiState.currentPathBeingScanned.isNotEmpty()) {
                                    uiState.currentPathBeingScanned
                                } else {
                                    stringResource(R.string.scanning_device_storage)
                                },
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 13.sp,
                                fontFamily = FontFamily.Monospace,
                                textAlign = TextAlign.Center,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    uiState.isSaving -> {
                        // State C: Saving Data
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(
                                color = palette.accent,
                                modifier = Modifier.size(32.dp),
                                strokeWidth = 3.dp
                            )
                            Text(
                                text = stringResource(R.string.scan_saving_data),
                                color = Color.White,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    uiState.isCompleted -> {
                        // State D: Completed
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(palette.accent.copy(alpha = 0.08f))
                                .border(1.dp, palette.accent.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
                                .padding(20.dp)
                        ) {
                            Text(
                                text = stringResource(R.string.scan_result_get_songs, uiState.totalScanned),
                                color = Color.White,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.scan_result_songs_added, uiState.addedCount),
                                color = palette.accent,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(R.string.scan_result_songs_filtered, uiState.filteredCount),
                                color = Color.White.copy(alpha = 0.7f),
                                fontSize = 14.sp,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    else -> {
                        // State A: Idle (Filter options & targeted folder indicator)
                        Column(
                            horizontalAlignment = Alignment.Start,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            // Target folder selection indicator if active
                            if (!uiState.selectedFolderPath.isNullOrEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(palette.accent.copy(alpha = 0.12f))
                                        .border(1.dp, palette.accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Folder,
                                            contentDescription = null,
                                            tint = palette.accent,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(R.string.target_folder_label, uiState.selectedFolderPath.orEmpty()),
                                            color = Color.White,
                                            fontSize = 12.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(
                                        onClick = { viewModel.onEvent(ScanLibraryEvent.OnClearFolderSelected) },
                                        modifier = Modifier.size(24.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = stringResource(R.string.clear_folder_selection),
                                            tint = Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }

                            // Filter 1: Exclude songs less than X Seconds
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        viewModel.onEvent(
                                            ScanLibraryEvent.SetMinDurationFilterEnabled(!uiState.isMinDurationFilterEnabled)
                                        )
                                    }
                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                            ) {
                                Checkbox(
                                    checked = uiState.isMinDurationFilterEnabled,
                                    onCheckedChange = { checked ->
                                        viewModel.onEvent(ScanLibraryEvent.SetMinDurationFilterEnabled(checked))
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = palette.accent,
                                        checkmarkColor = Color.Black,
                                        uncheckedColor = Color.White.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val secStr = "${uiState.minDurationSeconds}"
                                    val fullSecText = stringResource(R.string.filter_exclude_seconds_format, uiState.minDurationSeconds)
                                    val partsSec = fullSecText.split(secStr)
                                    val prefixSec = partsSec.firstOrNull().orEmpty()
                                    val suffixSec = partsSec.getOrNull(1).orEmpty()

                                    Text(
                                        text = prefixSec,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp
                                    )
                                    Text(
                                        text = secStr,
                                        color = palette.accent,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 20.sp,
                                        textDecoration = TextDecoration.Underline,
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .clickable { viewModel.onEvent(ScanLibraryEvent.ToggleDurationPicker(true)) }
                                    )
                                    Text(
                                        text = suffixSec,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp
                                    )
                                }
                            }

                            // Filter 2: Exclude songs less than Y Kb
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        viewModel.onEvent(
                                            ScanLibraryEvent.SetMinSizeFilterEnabled(!uiState.isMinSizeFilterEnabled)
                                        )
                                    }
                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                            ) {
                                Checkbox(
                                    checked = uiState.isMinSizeFilterEnabled,
                                    onCheckedChange = { checked ->
                                        viewModel.onEvent(ScanLibraryEvent.SetMinSizeFilterEnabled(checked))
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = palette.accent,
                                        checkmarkColor = Color.Black,
                                        uncheckedColor = Color.White.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    val kbStr = "${uiState.minSizeKb}"
                                    val fullKbText = stringResource(R.string.filter_exclude_kb_format, uiState.minSizeKb)
                                    val partsKb = fullKbText.split(kbStr)
                                    val prefixKb = partsKb.firstOrNull().orEmpty()
                                    val suffixKb = partsKb.getOrNull(1).orEmpty()

                                    Text(
                                        text = prefixKb,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp
                                    )
                                    Text(
                                        text = kbStr,
                                        color = palette.accent,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        lineHeight = 20.sp,
                                        textDecoration = TextDecoration.Underline,
                                        modifier = Modifier
                                            .padding(horizontal = 4.dp)
                                            .clickable { viewModel.onEvent(ScanLibraryEvent.ToggleSizePicker(true)) }
                                    )
                                    Text(
                                        text = suffixKb,
                                        color = Color.White,
                                        fontSize = 14.sp,
                                        lineHeight = 20.sp
                                    )
                                }
                            }

                            // Filter 3: Exclude Ringtone
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable {
                                        viewModel.onEvent(
                                            ScanLibraryEvent.SetExcludeRingtones(!uiState.excludeRingtones)
                                        )
                                    }
                                    .padding(vertical = 4.dp, horizontal = 4.dp)
                            ) {
                                Checkbox(
                                    checked = uiState.excludeRingtones,
                                    onCheckedChange = { checked ->
                                        viewModel.onEvent(ScanLibraryEvent.SetExcludeRingtones(checked))
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = palette.accent,
                                        checkmarkColor = Color.Black,
                                        uncheckedColor = Color.White.copy(alpha = 0.5f)
                                    ),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(
                                    text = stringResource(R.string.filter_exclude_ringtone),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    lineHeight = 20.sp
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // 4. Bottom Pill-Shaped Action Button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
            ) {
                Surface(
                    onClick = {
                        when {
                            uiState.isScanning || uiState.isSaving -> {
                                viewModel.onEvent(ScanLibraryEvent.StopScan)
                            }
                            uiState.isCompleted -> {
                                viewModel.onEvent(ScanLibraryEvent.ResetToIdle)
                            }
                            else -> {
                                val hasPermission = ContextCompat.checkSelfPermission(
                                    context,
                                    requiredPermission
                                ) == PackageManager.PERMISSION_GRANTED

                                if (hasPermission) {
                                    viewModel.onEvent(ScanLibraryEvent.StartScan)
                                } else {
                                    permissionLauncher.launch(requiredPermission)
                                }
                            }
                        }
                    },
                    shape = CircleShape,
                    color = palette.accent.copy(alpha = 0.15f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .border(1.5.dp, palette.accent, CircleShape)
                        .clip(CircleShape)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Text(
                            text = when {
                                uiState.isScanning || uiState.isSaving -> stringResource(R.string.scan_stop_button)
                                uiState.isCompleted -> stringResource(R.string.scan_complete_button)
                                else -> stringResource(R.string.scan_start_button)
                            },
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        // Duration Picker Dialog
        if (uiState.showDurationPicker) {
            val durationOptions = listOf(15, 30, 60, 90, 120)
            AlertDialog(
                onDismissRequest = { viewModel.onEvent(ScanLibraryEvent.ToggleDurationPicker(false)) },
                containerColor = palette.secondaryBackground,
                title = {
                    Text(
                        text = stringResource(R.string.select_min_duration),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        durationOptions.forEach { sec ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.onEvent(ScanLibraryEvent.SetMinDurationSeconds(sec))
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                RadioButton(
                                    selected = uiState.minDurationSeconds == sec,
                                    onClick = {
                                        viewModel.onEvent(ScanLibraryEvent.SetMinDurationSeconds(sec))
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = palette.accent)
                                )
                                Text(
                                    text = "$sec Seconds",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.onEvent(ScanLibraryEvent.ToggleDurationPicker(false)) }) {
                        Text(stringResource(R.string.cancel), color = palette.accent)
                    }
                }
            )
        }

        // Size Picker Dialog
        if (uiState.showSizePicker) {
            val sizeOptions = listOf(10, 50, 100, 500, 1000)
            AlertDialog(
                onDismissRequest = { viewModel.onEvent(ScanLibraryEvent.ToggleSizePicker(false)) },
                containerColor = palette.secondaryBackground,
                title = {
                    Text(
                        text = stringResource(R.string.select_min_size),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        sizeOptions.forEach { kb ->
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        viewModel.onEvent(ScanLibraryEvent.SetMinSizeKb(kb))
                                    }
                                    .padding(vertical = 8.dp)
                            ) {
                                RadioButton(
                                    selected = uiState.minSizeKb == kb,
                                    onClick = {
                                        viewModel.onEvent(ScanLibraryEvent.SetMinSizeKb(kb))
                                    },
                                    colors = RadioButtonDefaults.colors(selectedColor = palette.accent)
                                )
                                Text(
                                    text = "$kb Kb",
                                    color = Color.White,
                                    fontSize = 15.sp,
                                    modifier = Modifier.padding(start = 8.dp)
                                )
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { viewModel.onEvent(ScanLibraryEvent.ToggleSizePicker(false)) }) {
                        Text(stringResource(R.string.cancel), color = palette.accent)
                    }
                }
            )
        }

        // Cancel Confirmation Dialog
        if (uiState.showCancelConfirmDialog) {
            AlertDialog(
                onDismissRequest = { viewModel.onEvent(ScanLibraryEvent.ToggleCancelConfirmDialog(false)) },
                containerColor = palette.secondaryBackground,
                title = {
                    Text(
                        text = stringResource(R.string.scan_cancel_confirm_title),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                },
                text = {
                    Text(
                        text = stringResource(R.string.scan_cancel_confirm_message),
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = {
                            viewModel.onEvent(ScanLibraryEvent.ToggleCancelConfirmDialog(false))
                            viewModel.onEvent(ScanLibraryEvent.StopScan)
                            onBackClick()
                        }
                    ) {
                        Text(stringResource(R.string.ok), color = palette.accent, fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { viewModel.onEvent(ScanLibraryEvent.ToggleCancelConfirmDialog(false)) }
                    ) {
                        Text(stringResource(R.string.cancel), color = Color.White.copy(alpha = 0.7f))
                    }
                }
            )
        }
    }
}

/**
 * Resolves a human-readable file path or directory name from an open document tree Uri.
 */
private fun resolveFolderPathFromUri(uri: Uri): String {
    val rawPath = uri.path ?: return uri.toString()
    return try {
        val decoded = URLDecoder.decode(rawPath, "UTF-8")
        if (decoded.contains(":")) {
            val relativePath = decoded.substringAfter(":")
            val storageBase = "/storage/emulated/0"
            if (relativePath.isNotEmpty()) "$storageBase/$relativePath" else storageBase
        } else {
            decoded
        }
    } catch (_: Exception) {
        rawPath
    }
}
