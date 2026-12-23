package com.sftwr.cleandevelopment.musicplayer.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.SdStorage
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sftwr.cleandevelopment.musicplayer.designsystem.R
import com.sftwr.cleandevelopment.musicplayer.model.SongSortField
import com.sftwr.cleandevelopment.musicplayer.model.SongSortOption
import com.sftwr.cleandevelopment.musicplayer.model.SortDirection

/**
 * Data representation for a sort criteria menu item.
 */
data class SortOptionItem(
    val field: SongSortField,
    val titleRes: Int,
    val icon: ImageVector
)

/**
 * Modal Bottom Sheet presenting the 10 unified "Sort by" criteria matching reference specifications,
 * fully synced in real-time with the active [LocalColorPalette].
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortByBottomSheet(
    currentOption: SongSortOption,
    onSortFieldSelected: (SongSortField) -> Unit,
    onToggleSortDirection: () -> Unit,
    onDismissRequest: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colorPalette = LocalColorPalette.current
    val accent = colorPalette.accent
    val surfaceColor = colorPalette.secondaryBackground

    val options = listOf(
        SortOptionItem(SongSortField.ALPHABETICAL, R.string.sort_option_alphabetical, Icons.Default.SortByAlpha),
        SortOptionItem(SongSortField.YEAR, R.string.sort_option_year, Icons.Default.CalendarToday),
        SortOptionItem(SongSortField.ARTIST, R.string.sort_option_artist, Icons.Default.Person),
        SortOptionItem(SongSortField.ALBUM, R.string.sort_option_album, Icons.Default.Album),
        SortOptionItem(SongSortField.FOLDER, R.string.sort_option_folder, Icons.Default.Folder),
        SortOptionItem(SongSortField.DATE_ADDED, R.string.sort_option_date_added, Icons.Default.AccessTime),
        SortOptionItem(SongSortField.SIZE, R.string.sort_option_size, Icons.Default.SdStorage),
        SortOptionItem(SongSortField.DURATION, R.string.sort_option_duration, Icons.Default.Timer),
        SortOptionItem(SongSortField.RANDOM, R.string.sort_option_random, Icons.Default.Shuffle),
        SortOptionItem(SongSortField.PLAY_COUNT, R.string.sort_option_play_count, Icons.Default.Equalizer)
    )

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        sheetState = sheetState,
        containerColor = surfaceColor,
        contentColor = Color.White,
        dragHandle = {
            BottomSheetDefaults.DragHandle(
                color = accent.copy(alpha = 0.6f)
            )
        },
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = stringResource(R.string.sort_by),
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(vertical = 12.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                options.forEach { item ->
                    val isSelected = currentOption.field == item.field

                    SortOptionRow(
                        item = item,
                        isSelected = isSelected,
                        direction = currentOption.direction,
                        accentColor = accent,
                        onClick = {
                            if (isSelected) {
                                onToggleSortDirection()
                            } else {
                                onSortFieldSelected(item.field)
                            }
                        }
                    )
                }
            }
        }
    }
}

/**
 * Individual row item for a sort option inside [SortByBottomSheet].
 */
@Composable
fun SortOptionRow(
    item: SortOptionItem,
    isSelected: Boolean,
    direction: SortDirection,
    accentColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val contentColor = if (isSelected) accentColor else Color.White

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .background(
                color = if (isSelected) accentColor.copy(alpha = 0.15f) else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = item.icon,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = stringResource(item.titleRes),
                color = contentColor,
                fontSize = 16.sp,
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
            )
        }

        if (isSelected) {
            val directionIcon = if (direction == SortDirection.ASCENDING) {
                Icons.Default.ArrowUpward
            } else {
                Icons.Default.ArrowDownward
            }
            Icon(
                imageVector = directionIcon,
                contentDescription = null,
                tint = accentColor,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}
