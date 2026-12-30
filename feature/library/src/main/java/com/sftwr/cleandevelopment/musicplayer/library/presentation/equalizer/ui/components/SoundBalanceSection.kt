package com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.automirrored.filled.CompareArrows
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.GlassCard
import com.sftwr.cleandevelopment.musicplayer.domain.model.SoundBalanceConfig
import com.sftwr.cleandevelopment.musicplayer.home.R
import kotlin.math.abs

/**
 * Reusable Compose section for Sound Balance control (Left / Right stereo channel adjustment).
 * Includes master switch, balance slider (-1.0f to +1.0f), live readout, quick trim affordances, and reset.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SoundBalanceSection(
    config: SoundBalanceConfig,
    isEnabled: Boolean,
    accentColor: Color,
    onToggle: (Boolean) -> Unit,
    onBalanceChange: (Float) -> Unit,
    onReset: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectiveEnabled = isEnabled && config.enabled
    val balance = config.clampedBalance

    val readoutText = when {
        abs(balance) < 0.02f -> "Center"
        balance < 0f -> "${(abs(balance) * 100).toInt()}% L"
        else -> "${(balance * 100).toInt()}% R"
    }

    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.sound_balance),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.6f),
                    letterSpacing = 1.5.sp
                )
            )

            Switch(
                checked = config.enabled,
                onCheckedChange = onToggle,
                enabled = isEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = accentColor,
                    uncheckedThumbColor = Color.Gray,
                    uncheckedTrackColor = Color.DarkGray
                ),
                modifier = Modifier.semantics {
                    contentDescription = "Sound Balance Toggle Switch"
                }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        GlassCard(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(if (effectiveEnabled) 1.0f else 0.45f),
            shape = RoundedCornerShape(20.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.weight(0.7f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.CompareArrows,
                            contentDescription = stringResource(R.string.sound_balance),
                            tint = accentColor,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.sound_balance),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                ),
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = stringResource(R.string.sound_balance_desc),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = Color.White.copy(alpha = 0.5f)
                                ),
                                maxLines = 2,
                                softWrap = true,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Text(
                        text = readoutText,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp,
                            color = accentColor
                        ),
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.End,
                        modifier = Modifier.weight(0.3f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                Slider(
                    value = balance,
                    onValueChange = onBalanceChange,
                    valueRange = -1f..1f,
                    enabled = effectiveEnabled,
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .semantics {
                            contentDescription = "Sound Balance Slider $readoutText"
                        }
                )

                Spacer(modifier = Modifier.height(8.dp))

                // Left / Center / Right quick trim buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val buttonModifier = Modifier.weight(1f)
                    val buttonPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)

                    OutlinedButton(
                        onClick = { onBalanceChange((balance - 0.1f).coerceIn(-1f, 1f)) },
                        enabled = effectiveEnabled,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = buttonPadding,
                        modifier = buttonModifier
                    ) {
                        Text(
                            text = "${stringResource(R.string.left_channel)} (-10%)",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = onReset,
                        enabled = effectiveEnabled,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = buttonPadding,
                        modifier = buttonModifier
                    ) {
                        Text(
                            text = stringResource(R.string.reset_balance),
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    OutlinedButton(
                        onClick = { onBalanceChange((balance + 0.1f).coerceIn(-1f, 1f)) },
                        enabled = effectiveEnabled,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = buttonPadding,
                        modifier = buttonModifier
                    ) {
                        Text(
                            text = "${stringResource(R.string.right_channel)} (+10%)",
                            style = MaterialTheme.typography.labelSmall.copy(color = Color.White),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
