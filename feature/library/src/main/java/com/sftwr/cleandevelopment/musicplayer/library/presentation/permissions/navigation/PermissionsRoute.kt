package com.sftwr.cleandevelopment.musicplayer.library.presentation.permissions.navigation

import com.sftwr.cleandevelopment.musicplayer.library.presentation.permissions.ui.PermissionsScreen
import com.sftwr.cleandevelopment.musicplayer.library.presentation.permissions.viewmodel.PermissionsViewModel

import androidx.compose.runtime.Composable
import androidx.hilt.navigation.compose.hiltViewModel

/**
 * Stateful route component hosting the PermissionsScreen.
 */
@Composable
fun PermissionsRoute(
    onBackClick: () -> Unit,
    viewModel: PermissionsViewModel = hiltViewModel()
) {
    PermissionsScreen(
        viewModel = viewModel,
        onBackClick = onBackClick
    )
}
