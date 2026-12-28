package com.sftwr.cleandevelopment.musicplayer.domain.usecase

import javax.inject.Inject

/**
 * Domain UseCase to shuffle a collection/list of track items for playback.
 * Returns an empty list when the input collection is empty.
 */
class ShuffleTracksUseCase @Inject constructor() {
    operator fun <T> invoke(items: List<T>): List<T> {
        if (items.isEmpty()) return emptyList()
        return items.shuffled()
    }
}
