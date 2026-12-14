package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import com.sftwr.cleandevelopment.musicplayer.domain.repository.MediaScanRepository
import javax.inject.Inject

/**
 * Use case responsible for triggering a manual background scan of device media storage.
 */
class ScanMediaUseCase @Inject constructor(
    private val mediaScanRepository: MediaScanRepository
) {
    /**
     * Executes the scan operation in the media scan repository.
     */
    suspend operator fun invoke(
        targetFolderPath: String? = null,
        isMinDurationFilterEnabled: Boolean = true,
        minDurationSeconds: Int = 60,
        isMinSizeFilterEnabled: Boolean = true,
        minSizeKb: Int = 50,
        excludeRingtones: Boolean = true
    ) {
        mediaScanRepository.startScan(
            targetFolderPath = targetFolderPath,
            isMinDurationFilterEnabled = isMinDurationFilterEnabled,
            minDurationSeconds = minDurationSeconds,
            isMinSizeFilterEnabled = isMinSizeFilterEnabled,
            minSizeKb = minSizeKb,
            excludeRingtones = excludeRingtones
        )
    }
}
