package com.sftwr.cleandevelopment.musicplayer.library.presentation.trim.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.surfaceCard
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.model.SaveOption

@Composable
fun TrimSaveDialog(
    selectedOption: SaveOption,
    customFileName: String,
    isSaving: Boolean,
    saveProgress: Float,
    onOptionSelected: (SaveOption) -> Unit,
    onFileNameChanged: (String) -> Unit,
    onConfirmSave: () -> Unit,
    onDismiss: () -> Unit
) {
    val palette = LocalColorPalette.current
    val accentColor = palette.accent

    Dialog(onDismissRequest = { if (!isSaving) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surfaceCard,
            border = androidx.compose.foundation.BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = stringResource(R.string.save),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(16.dp))

                // File Name Input Field
                OutlinedTextField(
                    value = customFileName,
                    onValueChange = onFileNameChanged,
                    label = { Text(stringResource(R.string.file_name_label), color = Color.White.copy(alpha = 0.7f)) },
                    singleLine = true,
                    enabled = !isSaving,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = accentColor,
                        unfocusedBorderColor = Color.White.copy(alpha = 0.3f),
                        focusedTextColor = Color.White,
                        unfocusedTextColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Radio Choice 1: Save as New File
                OptionRow(
                    title = stringResource(R.string.save_as_new_file),
                    icon = Icons.Default.MusicNote,
                    selected = (selectedOption == SaveOption.NEW_FILE),
                    enabled = !isSaving,
                    onClick = { onOptionSelected(SaveOption.NEW_FILE) }
                )

                // Radio Choice 2: Set as Ringtone
                OptionRow(
                    title = stringResource(R.string.set_as_ringtone),
                    icon = Icons.Default.Notifications,
                    selected = (selectedOption == SaveOption.RINGTONE),
                    enabled = !isSaving,
                    onClick = { onOptionSelected(SaveOption.RINGTONE) }
                )

                // Radio Choice 3: Share Audio
                OptionRow(
                    title = stringResource(R.string.share_trimmed_audio),
                    icon = Icons.Default.Share,
                    selected = (selectedOption == SaveOption.SHARE),
                    enabled = !isSaving,
                    onClick = { onOptionSelected(SaveOption.SHARE) }
                )

                Spacer(modifier = Modifier.height(20.dp))

                if (isSaving) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        CircularProgressIndicator(
                            progress = { saveProgress.coerceIn(0.1f, 1.0f) },
                            color = accentColor,
                            modifier = Modifier.padding(end = 12.dp)
                        )
                        Text(
                            text = stringResource(R.string.saving_audio),
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(stringResource(R.string.cancel), color = Color.White.copy(alpha = 0.7f))
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        TextButton(onClick = onConfirmSave) {
                            Text(
                                stringResource(R.string.save),
                                color = accentColor,
                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun OptionRow(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val palette = LocalColorPalette.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(enabled = enabled, onClick = onClick)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = selected,
            onClick = if (enabled) onClick else null,
            colors = RadioButtonDefaults.colors(selectedColor = palette.accent)
        )

        Spacer(modifier = Modifier.width(8.dp))

        Icon(
            imageVector = icon,
            contentDescription = title,
            tint = if (selected) palette.accent else Color.White.copy(alpha = 0.7f)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (selected) Color.White else Color.White.copy(alpha = 0.8f)
        )
    }
}
