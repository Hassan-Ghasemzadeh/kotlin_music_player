package com.sftwr.cleandevelopment.musicplayer.library.presentation.visualizer

import com.sftwr.cleandevelopment.musicplayer.model.CircularVisualizerType

/**
 * Registry categorization for circular visualizer types separating custom standalone composable
 * renderers from Canvas-drawn circular spectral modes.
 */
object CircularVisualizerRegistry {

    val standaloneVisualizers = setOf(
        CircularVisualizerType.CRYSTAL_SONIC,
        CircularVisualizerType.DYNAMIC_SCALE,
        CircularVisualizerType.EXPLOSIVE_PARTICLES,
        CircularVisualizerType.PSYCHEDELIC_WAVES,
        CircularVisualizerType.FANTASY_PLANET,
    )

    fun isStandalone(type: CircularVisualizerType): Boolean = type in standaloneVisualizers
}
