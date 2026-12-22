package com.sftwr.cleandevelopment.musicplayer.data.repository

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.sftwr.cleandevelopment.musicplayer.domain.model.PermissionItem
import com.sftwr.cleandevelopment.musicplayer.domain.model.PermissionStatus
import com.sftwr.cleandevelopment.musicplayer.domain.repository.PermissionRepository
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class PermissionRepositoryImpl @Inject constructor(
    @param:ApplicationContext private val context: Context
) : PermissionRepository {

    override fun getRequiredPermissions(): List<PermissionItem> {
        val list = mutableListOf<PermissionItem>()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            list.add(
                PermissionItem(
                    permission = Manifest.permission.READ_MEDIA_AUDIO,
                    title = "Audio & Music Library Access",
                    description = "Required to scan, index, and play audio files stored on your device storage.",
                    status = checkPermissionStatus(Manifest.permission.READ_MEDIA_AUDIO)
                )
            )
            list.add(
                PermissionItem(
                    permission = Manifest.permission.POST_NOTIFICATIONS,
                    title = "Notifications & Media Controls",
                    description = "Required to display persistent music playback controls, mini-player, and timer updates in the notification shade.",
                    status = checkPermissionStatus(Manifest.permission.POST_NOTIFICATIONS)
                )
            )
        } else {
            list.add(
                PermissionItem(
                    permission = Manifest.permission.READ_EXTERNAL_STORAGE,
                    title = "Storage Access",
                    description = "Required to scan, read, and play music tracks from device storage.",
                    status = checkPermissionStatus(Manifest.permission.READ_EXTERNAL_STORAGE)
                )
            )
        }

        val isOverlayGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            android.provider.Settings.canDrawOverlays(context)
        } else {
            true
        }

        list.add(
            PermissionItem(
                permission = Manifest.permission.SYSTEM_ALERT_WINDOW,
                title = "Lock Screen Player Overlay Permission",
                description = "Allows displaying the custom full-screen player over the lock screen and other applications reliably.",
                status = if (isOverlayGranted) PermissionStatus.GRANTED else PermissionStatus.DENIED,
                isRequired = false
            )
        )

        val isWriteSettingsGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            android.provider.Settings.System.canWrite(context)
        } else {
            true
        }

        list.add(
            PermissionItem(
                permission = "android.permission.WRITE_SETTINGS",
                title = "Modify System Settings",
                description = "Required to set trimmed audio tracks as the system ringtone.",
                status = if (isWriteSettingsGranted) PermissionStatus.GRANTED else PermissionStatus.DENIED,
                isRequired = false
            )
        )

        return list
    }

    override fun checkPermissionStatus(permission: String): PermissionStatus {
        if (permission == "android.permission.WRITE_SETTINGS") {
            val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                android.provider.Settings.System.canWrite(context)
            } else {
                true
            }
            return if (granted) PermissionStatus.GRANTED else PermissionStatus.DENIED
        }

        val result = ContextCompat.checkSelfPermission(context, permission)
        return if (result == PackageManager.PERMISSION_GRANTED) {
            PermissionStatus.GRANTED
        } else {
            PermissionStatus.DENIED
        }
    }
}
