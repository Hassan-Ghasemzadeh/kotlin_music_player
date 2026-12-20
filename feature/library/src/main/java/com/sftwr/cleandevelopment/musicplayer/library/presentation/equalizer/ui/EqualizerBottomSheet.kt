package com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.ui

import com.sftwr.cleandevelopment.musicplayer.library.presentation.equalizer.viewmodel.EqualizerViewModel

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.SurroundSound
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.GlassCard
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.domain.model.*
import com.sftwr.cleandevelopment.musicplayer.domain.ad.AdManager
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerBand
import com.sftwr.cleandevelopment.musicplayer.domain.model.EqualizerPreset
import com.sftwr.cleandevelopment.musicplayer.domain.model.isBandCountFree
import com.sftwr.cleandevelopment.musicplayer.domain.model.isBandCountUnlocked
import com.sftwr.cleandevelopment.musicplayer.domain.model.isFree
import com.sftwr.cleandevelopment.musicplayer.domain.model.isPresetUnlocked
import com.sftwr.cleandevelopment.musicplayer.home.R
import com.sftwr.cleandevelopment.musicplayer.library.presentation.components.ad.showRewardedAdToUnlockFeature

/**
 * Custom Bottom Sheet Dialog providing a dark glassmorphic UI for tuning audio equalizer bands,
 * sound presets, Bass Boost, and Virtualizer effects.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    viewModel: EqualizerViewModel = hiltViewModel(),
    sheetState: SheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
    onDismissRequest: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val palette = LocalColorPalette.current
    val accent = palette.accent

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = palette.primaryBackground.copy(alpha = 0.96f),
        scrimColor = Color.Black.copy(alpha = 0.6f),
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(vertical = 10.dp)
                    .width(48.dp)
                    .height(4.dp)
                    .background(Color.White.copy(alpha = 0.3f), CircleShape)
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            EqualizerHeader(
                isEnabled = uiState.isEnabled,
                accentColor = accent,
                secondaryColor = palette.surfaceCard,
                onToggleEnabled = { viewModel.toggleEnabled(it) },
                onClose = onDismissRequest
            )

            Spacer(modifier = Modifier.height(20.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (uiState.isEnabled) 1.0f else 0.45f)
            ) {
                Column {
                    val context = LocalContext.current
                    val isAdFree by viewModel.adManager.isAdFree.collectAsStateWithLifecycle()

                    PresetsSection(
                        availablePresets = uiState.availablePresets,
                        currentPresetId = uiState.currentPresetId,
                        unlockedPresetId = uiState.unlockedPresetId,
                        isAdFree = isAdFree,
                        isEnabled = uiState.isEnabled,
                        accentColor = accent,
                        secondaryColor = palette.surfaceCard,
                        onPresetSelected = { preset ->
                            val isUnlocked = uiState.isPresetUnlocked(preset, isAdFree)

                            if (isUnlocked) {
                                viewModel.selectPreset(preset)
                            } else {
                                val wasPlaying = viewModel.pausePlaybackIfPlaying()
                                showRewardedAdToUnlockFeature(
                                    context = context,
                                    adManager = viewModel.adManager,
                                    featureName = "Equalizer Preset: ${preset.displayName}",
                                    onRewardUnlocked = {
                                        viewModel.unlockAndSelectPreset(preset)
                                        viewModel.resumePlaybackIfWasPlaying(wasPlaying)
                                    },
                                    onAdDismissOrError = {
                                        viewModel.resumePlaybackIfWasPlaying(wasPlaying)
                                    }
                                )
                            }
                        }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    FrequencyBandsSection(
                        bands = uiState.bands,
                        activeBandCount = uiState.bandCount,
                        unlockedBandCount = uiState.unlockedBandCount,
                        isAdFree = isAdFree,
                        isEnabled = uiState.isEnabled,
                        accentColor = accent,
                        secondaryColor = palette.surfaceCard,
                        onBandCountChanged = { count ->
                            val isUnlocked = uiState.isBandCountUnlocked(count, isAdFree)
                            if (isUnlocked) {
                                viewModel.setBandCount(count)
                            } else {
                                val wasPlaying = viewModel.pausePlaybackIfPlaying()
                                showRewardedAdToUnlockFeature(
                                    context = context,
                                    adManager = viewModel.adManager,
                                    featureName = "Equalizer Band Count: $count",
                                    onRewardUnlocked = {
                                        viewModel.unlockAndSetEqualizerBandCount(count)
                                        viewModel.resumePlaybackIfWasPlaying(wasPlaying)
                                    },
                                    onAdDismissOrError = {
                                        viewModel.resumePlaybackIfWasPlaying(wasPlaying)
                                    }
                                )
                            }
                        },
                        onBandLevelChanged = { index, levelMb ->
                            viewModel.setBandLevel(index, levelMb)
                        }
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    AudioEffectsSection(
                        bassBoost = uiState.bassBoostStrength,
                        virtualizer = uiState.virtualizerStrength,
                        isEnabled = uiState.isEnabled,
                        accentColor = accent,
                        onBassBoostChanged = { viewModel.setBassBoostStrength(it) },
                        onVirtualizerChanged = { viewModel.setVirtualizerStrength(it) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(32.dp))
        }
    }
}

@Composable
private fun EqualizerHeader(
    isEnabled: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    onToggleEnabled: (Boolean) -> Unit,
    onClose: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(
                                accentColor.copy(alpha = 0.3f),
                                secondaryColor.copy(alpha = 0.5f)
                            )
                        )
                    )
                    .border(1.dp, accentColor.copy(alpha = 0.6f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.GraphicEq,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = stringResource(R.string.equalizer_title),
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Switch(
                checked = isEnabled,
                onCheckedChange = onToggleEnabled,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.Black,
                    checkedTrackColor = accentColor,
                    uncheckedThumbColor = Color.White.copy(alpha = 0.7f),
                    uncheckedTrackColor = Color.White.copy(alpha = 0.2f)
                )
            )

            Spacer(modifier = Modifier.width(8.dp))

            IconButton(onClick = onClose) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = stringResource(R.string.close),
                    tint = Color.White.copy(alpha = 0.7f)
                )
            }
        }
    }
}

@Composable
private fun PresetsSection(
    availablePresets: List<EqualizerPreset>,
    currentPresetId: Short,
    unlockedPresetId: Short?,
    isAdFree: Boolean,
    isEnabled: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    onPresetSelected: (EqualizerPreset) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.presets),
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = Color.White.copy(alpha = 0.6f),
                letterSpacing = 1.5.sp
            ),
            modifier = Modifier.padding(bottom = 10.dp)
        )

        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(
                items = availablePresets,
                key = { it.id }
            ) { preset ->
                val isSelected = currentPresetId == preset.id
                val isUnlocked = isAdFree || preset.isFree() || preset.id == unlockedPresetId
                val shape = RoundedCornerShape(20.dp)

                Box(
                    modifier = Modifier
                        .clip(shape)
                        .background(
                            if (isSelected) {
                                Brush.linearGradient(
                                    listOf(
                                        accentColor.copy(alpha = 0.35f),
                                        secondaryColor.copy(alpha = 0.45f)
                                    )
                                )
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.08f),
                                        Color.White.copy(alpha = 0.03f)
                                    )
                                )
                            }
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accentColor else Color.White.copy(alpha = 0.15f),
                            shape = shape
                        )
                        .clickable {
                            onPresetSelected(preset)
                        }
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (!isUnlocked) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Locked",
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = preset.name,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) accentColor else Color.White.copy(alpha = 0.8f)
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FrequencyBandsSection(
    bands: List<EqualizerBand>,
    activeBandCount: Int,
    unlockedBandCount: Int?,
    isAdFree: Boolean,
    isEnabled: Boolean,
    accentColor: Color,
    secondaryColor: Color,
    onBandCountChanged: (Int) -> Unit,
    onBandLevelChanged: (bandIndex: Short, levelMb: Short) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(R.string.frequency_bands),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White.copy(alpha = 0.6f),
                    letterSpacing = 1.5.sp
                )
            )

            Text(
                text = "±15 dB",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.4f),
                    fontSize = 10.sp
                )
            )
        }

        // Band Count Selector Chips (5, 10, 16, 24)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EqualizerPreset.SUPPORTED_BAND_COUNTS.forEach { count ->
                val isSelected = count == activeBandCount
                val isUnlocked = isAdFree || isBandCountFree(count) || count == unlockedBandCount
                val shape = RoundedCornerShape(16.dp)

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp)
                        .clip(shape)
                        .background(
                            if (isSelected) {
                                Brush.linearGradient(
                                    listOf(
                                        accentColor.copy(alpha = 0.35f),
                                        secondaryColor.copy(alpha = 0.45f)
                                    )
                                )
                            } else {
                                Brush.linearGradient(
                                    listOf(
                                        Color.White.copy(alpha = 0.08f),
                                        Color.White.copy(alpha = 0.03f)
                                    )
                                )
                            }
                        )
                        .border(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) accentColor else Color.White.copy(alpha = 0.15f),
                            shape = shape
                        )
                        .clickable {
                            onBandCountChanged(count)
                        }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        if (!isUnlocked) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = "Locked",
                                tint = Color(0xFFFFD54F),
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(modifier = Modifier.width(2.dp))
                        }
                        Text(
                            text = stringResource(R.string.bands_format, count),
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) accentColor else Color.White.copy(alpha = 0.8f)
                            )
                        )
                    }
                }
            }
        }

        // Chunk bands into stacked vertical rows of up to 5 bands per group
        val bandGroups = remember(bands) { bands.chunked(5) }

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            bandGroups.forEach { groupBands ->
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 14.dp)
                    ) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                groupBands.forEach { band ->
                                    key(band.index, band.centerFreqHz) {
                                        EqualizerBandItem(
                                            band = band,
                                            isEnabled = isEnabled,
                                            accentColor = accentColor,
                                            onLevelChanged = { levelMb ->
                                                onBandLevelChanged(band.index, levelMb)
                                            },
                                            modifier = Modifier.weight(1f)
                                        )
                                    }
                                }
                                if (groupBands.size < 5) {
                                    repeat(5 - groupBands.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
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
private fun EqualizerBandItem(
    band: EqualizerBand,
    isEnabled: Boolean,
    accentColor: Color,
    onLevelChanged: (Short) -> Unit,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var localLevelMb by remember(band.index, band.centerFreqHz) {
        mutableFloatStateOf(band.currentLevelMb.toFloat())
    }
    androidx.compose.runtime.LaunchedEffect(band.currentLevelMb, isDragging) {
        if (!isDragging) {
            localLevelMb = band.currentLevelMb.toFloat()
        }
    }
    val displayLevelMb = if (isDragging) localLevelMb.toInt().toShort() else band.currentLevelMb
    val levelDb = displayLevelMb / 100f
    val formattedDb = when {
        levelDb > 0 -> "+%.1f".format(levelDb)
        levelDb < 0 -> "%.1f".format(levelDb)
        else -> "0.0"
    }

    val minLevelMb = band.minLevelMb.toFloat()
    val maxLevelMb = band.maxLevelMb.toFloat()
    val faderHeight = 180.dp

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        // Gain readout text at top
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(
                    if (displayLevelMb != 0.toShort() && isEnabled) {
                        accentColor.copy(alpha = 0.2f)
                    } else {
                        Color.Transparent
                    }
                )
                .padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "$formattedDb dB",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    fontWeight = if (displayLevelMb != 0.toShort()) FontWeight.Bold else FontWeight.Medium,
                    color = if (!isEnabled) {
                        Color.White.copy(alpha = 0.3f)
                    } else if (displayLevelMb != 0.toShort()) {
                        accentColor
                    } else {
                        Color.White.copy(alpha = 0.5f)
                    }
                ),
                maxLines = 1
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Vertical Fader Track & Thumb container with touch drag handling
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(faderHeight)
                .pointerInput(isEnabled, band.minLevelMb, band.maxLevelMb) {
                    if (!isEnabled) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        down.consume()
                        isDragging = true
                        val heightPx = size.height.toFloat()
                        if (heightPx > 0) {
                            val fraction = (1f - (down.position.y / heightPx)).coerceIn(0f, 1f)
                            val level = minLevelMb + fraction * (maxLevelMb - minLevelMb)
                            localLevelMb = level
                            onLevelChanged(level.toInt().toShort())
                        }

                        drag(down.id) { change ->
                            change.consume()
                            if (heightPx > 0) {
                                val fraction =
                                    (1f - (change.position.y / heightPx)).coerceIn(0f, 1f)
                                val level = minLevelMb + fraction * (maxLevelMb - minLevelMb)
                                localLevelMb = level
                                onLevelChanged(level.toInt().toShort())
                            }
                        }
                        isDragging = false
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            val currentLevel = if (isDragging) localLevelMb else band.currentLevelMb.toFloat()
            val fraction =
                ((currentLevel - minLevelMb) / (maxLevelMb - minLevelMb)).coerceIn(0f, 1f)

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight()
            ) {
                val trackWidth = 8.dp.toPx()
                val centerX = size.width / 2f
                val trackLeft = centerX - trackWidth / 2f
                val trackTop = 0f
                val trackHeight = size.height

                val centerZeroY = trackHeight * 0.5f

                val activeColor = if (isEnabled) accentColor else accentColor.copy(alpha = 0.3f)
                val trackBgColor = Color.White.copy(alpha = if (isEnabled) 0.12f else 0.05f)
                val centerGuideColor = Color.White.copy(alpha = 0.3f)

                // 1. Inactive background track
                drawRoundRect(
                    color = trackBgColor,
                    topLeft = Offset(trackLeft, trackTop),
                    size = Size(trackWidth, trackHeight),
                    cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
                )

                // 2. 0 dB reference center tick line
                drawLine(
                    color = centerGuideColor,
                    start = Offset(centerX - 10.dp.toPx(), centerZeroY),
                    end = Offset(centerX + 10.dp.toPx(), centerZeroY),
                    strokeWidth = 1.dp.toPx()
                )

                // 3. Center-origin active fill (from centerZeroY up for boost, down for cut)
                val thumbY = (1f - fraction) * trackHeight
                if (thumbY < centerZeroY) {
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(trackLeft, thumbY),
                        size = Size(trackWidth, centerZeroY - thumbY),
                        cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
                    )
                } else if (thumbY > centerZeroY) {
                    drawRoundRect(
                        color = activeColor,
                        topLeft = Offset(trackLeft, centerZeroY),
                        size = Size(trackWidth, thumbY - centerZeroY),
                        cornerRadius = CornerRadius(trackWidth / 2f, trackWidth / 2f)
                    )
                }

                // 4. Vertical Fader Knob (sleek metallic/dark fader handle with accent indicator)
                val knobWidth = (size.width * 0.7f).coerceIn(24.dp.toPx(), 36.dp.toPx())
                val knobHeight = 16.dp.toPx()
                val knobLeft = centerX - knobWidth / 2f
                val knobTop = (thumbY - knobHeight / 2f).coerceIn(0f, trackHeight - knobHeight)

                drawRoundRect(
                    color = if (isEnabled) Color(0xFF1E1E24) else Color(0xFF2A2A30),
                    topLeft = Offset(knobLeft, knobTop),
                    size = Size(knobWidth, knobHeight),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                )

                drawRoundRect(
                    color = if (isEnabled) {
                        if (isDragging) accentColor else activeColor.copy(alpha = 0.8f)
                    } else {
                        Color.White.copy(alpha = 0.2f)
                    },
                    topLeft = Offset(knobLeft, knobTop),
                    size = Size(knobWidth, knobHeight),
                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                    style = Stroke(width = 1.5.dp.toPx())
                )

                drawLine(
                    color = if (isEnabled) accentColor else Color.White.copy(alpha = 0.4f),
                    start = Offset(knobLeft + 4.dp.toPx(), knobTop + knobHeight / 2f),
                    end = Offset(knobLeft + knobWidth - 4.dp.toPx(), knobTop + knobHeight / 2f),
                    strokeWidth = 2.dp.toPx()
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Frequency Label
        Text(
            text = band.label,
            style = MaterialTheme.typography.labelMedium.copy(
                fontWeight = FontWeight.SemiBold,
                color = if (isEnabled) Color.White.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.4f),
                fontSize = 11.sp
            ),
            textAlign = TextAlign.Center,
            maxLines = 1
        )
    }
}

@Composable
private fun AudioEffectsSection(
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
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accentColor,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column {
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

            Text(
                text = "$percentage%",
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.Bold,
                    color = accentColor
                )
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
