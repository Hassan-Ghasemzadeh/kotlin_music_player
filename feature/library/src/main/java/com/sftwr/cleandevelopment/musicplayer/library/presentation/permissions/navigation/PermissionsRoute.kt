package com.sftwr.cleandevelopment.musicplayer.library.presentation.permissions.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.sftwr.cleandevelopment.musicplayer.library.presentation.permissions.ui.PermissionsScreen
import com.sftwr.cleandevelopment.musicplayer.library.presentation.permissions.viewmodel.PermissionsViewModel

/**
 * Stateful route component hosting the NotificationsScreen / PermissionsScreen.
 */
@Composable
fun PermissionsRoute(
    onBackClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PermissionsViewModel = hiltViewModel()
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    PermissionsScreen(
        viewModel = viewModel,
        onBackClick = onBackClick,
        modifier = modifier
    )
}
