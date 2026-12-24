package com.sftwr.cleandevelopment.musicplayer.library.presentation.search.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.LocalColorPalette
import com.sftwr.cleandevelopment.musicplayer.designsystem.component.accent
import com.sftwr.cleandevelopment.musicplayer.domain.model.SearchCategory
import com.sftwr.cleandevelopment.musicplayer.home.R

@Composable
fun SearchCategoryFilterChips(
    selectedCategory: SearchCategory,
    onCategorySelect: (SearchCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    val categories = SearchCategory.entries

    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(categories, key = { it.name }) { category ->
            val isSelected = category == selectedCategory
            val accentColor = LocalColorPalette.current.accent

            FilterChip(
                selected = isSelected,
                onClick = { onCategorySelect(category) },
                label = {
                    Text(
                        text = when (category) {
                            SearchCategory.ALL -> stringResource(R.string.search_category_all)
                            SearchCategory.SONGS -> stringResource(R.string.search_category_songs)
                            SearchCategory.ALBUMS -> stringResource(R.string.search_category_albums)
                            SearchCategory.ARTISTS -> stringResource(R.string.search_category_artists)
                            SearchCategory.GENRES -> stringResource(R.string.search_category_genres)
                            SearchCategory.PLAYLISTS -> stringResource(R.string.search_category_playlists)
                        },
                        style = MaterialTheme.typography.labelMedium
                    )
                },
                shape = RoundedCornerShape(16.dp),
                colors = FilterChipDefaults.filterChipColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    labelColor = Color.White.copy(alpha = 0.7f),
                    selectedContainerColor = accentColor,
                    selectedLabelColor = Color.Black
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = isSelected,
                    borderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                    selectedBorderColor = accentColor
                )
            )
        }
    }
}
