package com.sftwr.cleandevelopment.musicplayer.library.presentation.permissions.viewmodel

import android.content.Context
import android.widget.Toast
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.sftwr.cleandevelopment.musicplayer.domain.model.PermissionStatus
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.CheckPermissionsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.GetSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.domain.usecase.UpdateControlsSettingsUseCase
import com.sftwr.cleandevelopment.musicplayer.library.presentation.lockscreen.helper.LockScreenPermissionHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PermissionsViewModel @Inject constructor(
    private val checkPermissionsUseCase: CheckPermissionsUseCase,
    private val getSettingsUseCase: GetSettingsUseCase,
    private val updateControlsSettingsUseCase: UpdateControlsSettingsUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow(PermissionsUiState())
    val uiState: StateFlow<PermissionsUiState> = _uiState.asStateFlow()

    val isLockScreenPlayerEnabled: StateFlow<Boolean> = getSettingsUseCase()
        .map { it.lockScreenPlayerEnabled }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    init {
        refreshPermissions()
    }

    fun refreshPermissions() {
        val permissions = checkPermissionsUseCase()
        val allGranted = permissions.isNotEmpty() && permissions.all { it.status == PermissionStatus.GRANTED }
        _uiState.update {
            it.copy(
                permissions = permissions,
                allGranted = allGranted
            )
        }
    }

    /**
     * Requirement 1: Check-Then-Grant Before Enabling.
     * Checks if notification & overlay permissions are granted before turning on Lock Screen Player.
     */
    fun onToggleLockScreenPlayer(
        enabled: Boolean,
        context: Context,
        onRequestNotificationPermission: () -> Unit,
        onOpenOverlaySettings: () -> Unit
    ) {
        if (!enabled) {
            viewModelScope.launch {
                updateControlsSettingsUseCase.setLockScreenPlayerEnabled(false)
            }
            return
        }

        val notificationGranted = LockScreenPermissionHelper.isNotificationPermissionGranted(context)
        val overlayGranted = LockScreenPermissionHelper.isOverlayPermissionGranted(context)

        if (!notificationGranted) {
            Toast.makeText(context, context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.lockscreen_permission_notification_required), Toast.LENGTH_SHORT).show()
            onRequestNotificationPermission()
            return
        }

        if (!overlayGranted) {
            Toast.makeText(context, context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.lockscreen_permission_overlay_recommended), Toast.LENGTH_SHORT).show()
            onOpenOverlaySettings()
            return
        }

        viewModelScope.launch {
            updateControlsSettingsUseCase.setLockScreenPlayerEnabled(true)
            Toast.makeText(context, context.getString(com.sftwr.cleandevelopment.musicplayer.home.R.string.lockscreen_player_enabled_toast), Toast.LENGTH_SHORT).show()
        }
    }
}
