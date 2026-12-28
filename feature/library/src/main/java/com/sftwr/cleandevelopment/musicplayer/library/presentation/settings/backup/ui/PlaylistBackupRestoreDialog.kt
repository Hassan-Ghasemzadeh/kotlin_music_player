package com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.backup.ui

import android.net.Uri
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.primaryBackground
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.secondaryBackground
import com.sftwr.cleandevelopment.musicplayer.domain.model.PlaylistImportConflict
import com.sftwr.cleandevelopment.musicplayer.domain.model.RestoreConflictPolicy
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.backup.viewmodel.PlaylistBackupUiState
import com.sftwr.cleandevelopment.musicplayer.library.presentation.settings.backup.viewmodel.PlaylistBackupViewModel
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlaylistBackupRestoreDialog(
    viewModel: PlaylistBackupViewModel = hiltViewModel(),
    onDismiss: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val palette = LocalColorPalette.current
    val accent = palette.accent

    val createBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("audio/x-mpegurl")
    ) { uri: Uri? ->
        uri?.let { viewModel.exportPlaylists(it) }
    }

    val restoreBackupLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.importPlaylists(uris)
        }
    }

    LaunchedEffect(Unit) {
        viewModel.eventFlow.collectLatest { event ->
            when (event) {
                is PlaylistBackupViewModel.UiEvent.ShowToast -> {
                    android.widget.Toast.makeText(context, event.message, android.widget.Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = palette.secondaryBackground
    ) {
        val conflictAnalysis = uiState.conflictAnalysis

        if (conflictAnalysis != null) {
            ConflictResolutionContent(
                uiState = uiState,
                accent = accent,
                palettePrimary = palette.primaryBackground,
                onApplyToAllChanged = { viewModel.setApplyToAllConflicting(it) },
                onGlobalPolicySelected = { viewModel.setGlobalConflictPolicy(it) },
                onPerPlaylistPolicySelected = { key, policy -> viewModel.setPerPlaylistConflictPolicy(key, policy) },
                onConfirm = { viewModel.confirmRestore() },
                onCancel = { viewModel.dismissConflictDialog() }
            )
        } else {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 24.dp, end = 24.dp, bottom = 36.dp, top = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = listOf(
                                    accent.copy(alpha = 0.35f),
                                    Color(0xFF2C1454)
                                )
                            )
                        )
                        .border(1.5.dp, accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Backup,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Text(
                    text = stringResource(R.string.playlist_backup_dialog_title),
                    color = Color.White,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )

                if (uiState.isLoading) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(color = accent)
                        uiState.restoreProgress?.let { (current, total) ->
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Restoring file $current of $total...",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.export_playlists),
                            color = accent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        if (uiState.playlists.isEmpty()) {
                            Text(
                                text = stringResource(R.string.no_custom_playlists_backup),
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 12.dp)
                            )
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.toggleSelectAll(!uiState.isAllSelected) }
                                    .padding(vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = uiState.isAllSelected,
                                    onCheckedChange = { viewModel.toggleSelectAll(it) },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = accent,
                                        uncheckedColor = Color.White.copy(alpha = 0.6f),
                                        checkmarkColor = palette.primaryBackground
                                    )
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.select_all),
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }

                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                items(uiState.playlists, key = { it.id }) { playlist ->
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { viewModel.toggleSelection(playlist.id) }
                                            .padding(horizontal = 8.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = playlist.isSelected,
                                            onCheckedChange = { viewModel.toggleSelection(playlist.id) },
                                            colors = CheckboxDefaults.colors(
                                                checkedColor = accent,
                                                uncheckedColor = Color.White.copy(alpha = 0.6f),
                                                checkmarkColor = palette.primaryBackground
                                            )
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = playlist.name,
                                                color = Color.White,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.Medium
                                            )
                                            Text(
                                                text = "${playlist.trackCount} tracks",
                                                color = Color.White.copy(alpha = 0.6f),
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Button(
                                onClick = {
                                    val fileName = "playlists_backup_${System.currentTimeMillis()}.m3u"
                                    createBackupLauncher.launch(fileName)
                                },
                                enabled = uiState.playlists.any { it.isSelected },
                                modifier = Modifier.fillMaxWidth(),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = accent,
                                    contentColor = palette.primaryBackground
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Backup,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.create_backup),
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = stringResource(R.string.restore_playlists),
                            color = accent,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )

                        Text(
                            text = stringResource(R.string.restore_playlists_desc),
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        OutlinedButton(
                            onClick = {
                                restoreBackupLauncher.launch(
                                    arrayOf(
                                        "audio/x-mpegurl",
                                        "audio/mpegurl",
                                        "application/x-mpegurl",
                                        "text/plain",
                                        "application/json",
                                        "*/*"
                                    )
                                )
                            },
                            enabled = !uiState.isLoading,
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.outlinedButtonColors(
                                contentColor = Color.White,
                                disabledContentColor = Color.White.copy(alpha = 0.4f)
                            ),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (!uiState.isLoading) accent.copy(alpha = 0.5f) else Color.White.copy(alpha = 0.2f)
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Restore,
                                contentDescription = null,
                                tint = if (!uiState.isLoading) accent else Color.White.copy(alpha = 0.4f),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.restore_from_file),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        uiState.lastRestoreResult?.failedFiles?.takeIf { it.isNotEmpty() }?.let { failed ->
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x33FF5252))
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "Failed to import ${failed.size} file(s):",
                                    color = Color(0xFFFF8A80),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                failed.forEach { f ->
                                    Text(
                                        text = "• ${f.fileName}: ${f.errorMessage}",
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ConflictResolutionContent(
    uiState: PlaylistBackupUiState,
    accent: Color,
    palettePrimary: Color,
    onApplyToAllChanged: (Boolean) -> Unit,
    onGlobalPolicySelected: (RestoreConflictPolicy) -> Unit,
    onPerPlaylistPolicySelected: (String, RestoreConflictPolicy) -> Unit,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val analysis = uiState.conflictAnalysis ?: return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, bottom = 28.dp, top = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = Icons.Default.Warning,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(36.dp)
        )

        Text(
            text = stringResource(R.string.playlist_conflict_dialog_title),
            color = Color.White,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )

        Text(
            text = stringResource(R.string.playlist_conflict_dialog_desc),
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 13.sp,
            textAlign = TextAlign.Center
        )

        if (analysis.conflicts.size > 1) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onApplyToAllChanged(!uiState.applyToAllConflicting) }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(
                    checked = uiState.applyToAllConflicting,
                    onCheckedChange = onApplyToAllChanged,
                    colors = CheckboxDefaults.colors(
                        checkedColor = accent,
                        uncheckedColor = Color.White.copy(alpha = 0.6f),
                        checkmarkColor = palettePrimary
                    )
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.apply_to_all_conflicts),
                    color = Color.White,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        if (uiState.applyToAllConflicting || analysis.conflicts.size == 1) {
            PolicySelectionGroup(
                selectedPolicy = uiState.globalConflictPolicy,
                accent = accent,
                onPolicySelected = onGlobalPolicySelected
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(analysis.conflicts, key = { conflict: PlaylistImportConflict -> conflict.incomingPlaylist.uuid ?: conflict.incomingPlaylist.name }) { conflict ->
                    val key = conflict.incomingPlaylist.uuid ?: conflict.incomingPlaylist.name
                    val currentPolicy = uiState.perPlaylistConflictPolicies[key] ?: RestoreConflictPolicy.MERGE

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = conflict.incomingPlaylist.name,
                            color = accent,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Existing: ${conflict.existingTrackCount} tracks | Backup: ${conflict.incomingPlaylist.tracks.size} tracks",
                            color = Color.White.copy(alpha = 0.6f),
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        PolicySelectionGroup(
                            selectedPolicy = currentPolicy,
                            accent = accent,
                            onPolicySelected = { policy -> onPerPlaylistPolicySelected(key, policy) }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.cancel_restore),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }

            Button(
                onClick = onConfirm,
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(
                    containerColor = accent,
                    contentColor = palettePrimary
                ),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = stringResource(R.string.confirm_restore),
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun PolicySelectionGroup(
    selectedPolicy: RestoreConflictPolicy,
    accent: Color,
    onPolicySelected: (RestoreConflictPolicy) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        PolicyOptionRow(
            label = stringResource(R.string.conflict_option_merge),
            selected = selectedPolicy == RestoreConflictPolicy.MERGE,
            accent = accent,
            onClick = { onPolicySelected(RestoreConflictPolicy.MERGE) }
        )
        PolicyOptionRow(
            label = stringResource(R.string.conflict_option_skip),
            selected = selectedPolicy == RestoreConflictPolicy.SKIP,
            accent = accent,
            onClick = { onPolicySelected(RestoreConflictPolicy.SKIP) }
        )
        PolicyOptionRow(
            label = stringResource(R.string.conflict_option_replace),
            selected = selectedPolicy == RestoreConflictPolicy.REPLACE,
            accent = accent,
            onClick = { onPolicySelected(RestoreConflictPolicy.REPLACE) }
        )
        PolicyOptionRow(
            label = stringResource(R.string.conflict_option_keep_both),
            selected = selectedPolicy == RestoreConflictPolicy.KEEP_BOTH,
            accent = accent,
            onClick = { onPolicySelected(RestoreConflictPolicy.KEEP_BOTH) }
        )
    }
}

@Composable
private fun PolicyOptionRow(
    label: String,
    selected: Boolean,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(6.dp))
            .clickable { onClick() }
            .padding(horizontal = 4.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = onClick,
            colors = RadioButtonDefaults.colors(
                selectedColor = accent,
                unselectedColor = Color.White.copy(alpha = 0.6f)
            )
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 13.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}
