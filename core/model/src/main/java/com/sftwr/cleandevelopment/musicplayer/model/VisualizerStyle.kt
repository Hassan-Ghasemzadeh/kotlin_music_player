package com.sftwr.cleandevelopment.musicplayer.model

/**
 * Enum representing available audio visualizer styles with details for preview, title, description, and visualizer type.
 */
enum class VisualizerStyle(
    val id: String,
    val title: String,
    val description: String,
    val type: CircularVisualizerType
) {
    NEON_ORBITAL_WAVE(
        id = "circular_wave",
        title = "Circular Wave",
        description = "Dual orbital wave reflections matching audio frequencies",
        type = CircularVisualizerType.NEON_ORBITAL_WAVE
    ),
    SPECTRUM_BARS(
        id = "spectrum_bars",
        title = "Spectrum Bars",
        description = "Geometric polygon matrix with interconnected spectrum lines",
        type = CircularVisualizerType.NEON_POLYGON_RING
    ),

    SINGULARITY_VORTEX(
        id = "singularity_vortex",
        title = "Singularity Vortex",
        description = "Rotating gravitational vortex swallowing sound waves",
        type = CircularVisualizerType.NEON_SINGULARITY_VORTEX
    ),
    NEURAL_SYNAPSE(
        id = "neural_synapse",
        title = "Neural Synapse",
        description = "Interconnected neural synapse and brain light patterns",
        type = CircularVisualizerType.NEON_NEURAL_SYNAPSE
    ),
    PLASMA_STORM(
        id = "plasma_storm",
        title = "Plasma Storm",
        description = "Plasma storm with dancing electrical audio sparks",
        type = CircularVisualizerType.NEON_PLASMA_STORM
    ),
    CYBER_MATRIX_GRID(
        id = "cyber_matrix_grid",
        title = "Cyber Matrix Grid",
        description = "Digital matrix grid rising with audio frequency waves",
        type = CircularVisualizerType.NEON_CYBER_MATRIX_GRID
    ),

    CRYSTAL_SONIC(
        id = "crystal_sonic",
        title = "Crystal Sonic",
        description = "3D Crystal Sonic visualizer with audio-reactive DNA ring and particles",
        type = CircularVisualizerType.CRYSTAL_SONIC
    ),
    DYNAMIC_SCALE(
        id = "dynamic_scale",
        title = "Dynamic Scale",
        description = "Rhythmic frequency bars expanding dynamically to the beat",
        type = CircularVisualizerType.DYNAMIC_SCALE
    ),
    PSYCHEDELIC_WAVES(
        id = "psychedelic_waves",
        title = "Psychedelic Waves",
        description = "Organic flowing wave rings radiating outward in neon gradient colors",
        type = CircularVisualizerType.PSYCHEDELIC_WAVES
    ),
    FANTASY_PLANET(
        id = "fantasy_planet",
        title = "Fantasy Planet",
        description = "Cosmic planet with audio-reactive starfield particles, orbit rings, and glowing orbiting satellites",
        type = CircularVisualizerType.FANTASY_PLANET
    );

    companion object {
        val DEFAULT = FANTASY_PLANET

        fun fromId(id: String?): VisualizerStyle {
            if (id.isNullOrBlank()) return DEFAULT
            return entries.find {
                it.id.equals(id, ignoreCase = true) ||
                        it.name.equals(id, ignoreCase = true) ||
                        it.type.name.equals(id, ignoreCase = true) ||
                        it.type.key.equals(id, ignoreCase = true)
            } ?: DEFAULT
        }
    }
}