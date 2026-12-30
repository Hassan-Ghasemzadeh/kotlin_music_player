package com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.GlassCard
import com.sftwr.cleandevelopment.musicplayer.home.R

@Composable
fun AudioEffectsSection(
    bassBoost: Short,
    virtualizer: Short,
    isEnabled: Boolean,
    accentColor: Color,
    onBassBoostChanged: (Short) -> Unit,
    onVirtualizerChanged: (Short) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.audio_effects),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.6f),
                letterSpacing = 1.5.sp
            ),
            modifier = Modifier.padding(bottom = 12.dp)
        )

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                EffectSliderRow(
                    title = stringResource(R.string.bass_boost),
                    subtitle = "Enhance low audio frequencies",
                    icon = Icons.Default.MusicNote,
                    value = bassBoost,
                    maxValue = 1000,
                    isEnabled = isEnabled,
                    accentColor = accentColor,
                    onValueChanged = onBassBoostChanged
                )

                Spacer(modifier = Modifier.height(16.dp))

                EffectSliderRow(
                    title = stringResource(R.string.virtualizer),
                    subtitle = "Create spatial audio width effect",
                    icon = Icons.Default.SurroundSound,
                    value = virtualizer,
                    maxValue = 1000,
                    isEnabled = isEnabled,
                    accentColor = accentColor,
                    onValueChanged = onVirtualizerChanged
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EffectSliderRow(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: Short,
    maxValue: Short,
    isEnabled: Boolean,
    accentColor: Color,
    onValueChanged: (Short) -> Unit
) {
    val percentage = ((value.toFloat() / maxValue.toFloat()) * 100).toInt()

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = Color.White.copy(alpha = 0.5f)
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Text(
                text = "$percentage%",
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = accentColor
                ),
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(4.dp))

        Slider(
            value = value.toFloat(),
            onValueChange = { onValueChanged(it.toInt().toShort()) },
            valueRange = 0f..maxValue.toFloat(),
            enabled = isEnabled,
            thumb = {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(accentColor, CircleShape)
                        .border(1.5.dp, Color.Black, CircleShape)
                )
            },
            colors = SliderDefaults.colors(
                activeTrackColor = accentColor,
                inactiveTrackColor = Color.White.copy(alpha = 0.15f),
                disabledActiveTrackColor = accentColor.copy(alpha = 0.3f),
                disabledInactiveTrackColor = Color.White.copy(alpha = 0.08f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}
