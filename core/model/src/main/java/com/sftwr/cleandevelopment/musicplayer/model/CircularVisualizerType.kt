package com.sftwr.cleandevelopment.musicplayer.model

/**
 * Enum representing circular visualizer styles with unique keys and titles.
 */
enum class CircularVisualizerType(
    val key: String,
    val title: String,
    val isBarType: Boolean = false
) {
    NEON_ORBITAL_WAVE("neon_orbital_wave", "NEON ORBITAL WAVE"),
    NEON_POLYGON_RING("neon_polygon_ring", "NEON POLYGON RING"),
    NEON_SINGULARITY_VORTEX("neon_singularity_vortex", "NEON SINGULARITY VORTEX"),
    NEON_NEURAL_SYNAPSE("neon_neural_synapse", "NEON NEURAL SYNAPSE"),
    NEON_PLASMA_STORM("neon_plasma_storm", "NEON PLASMA STORM"),
    NEON_CYBER_MATRIX_GRID("neon_cyber_matrix_grid", "NEON CYBER MATRIX GRID"),
    CRYSTAL_SONIC("crystal_sonic", "CRYSTAL SONIC"),
    DYNAMIC_SCALE("dynamic_scale", "DYNAMIC SCALE"),
    PSYCHEDELIC_WAVES("psychedelic_waves", "PSYCHEDELIC WAVES"),
    FANTASY_PLANET("fantasy_planet", "FANTASY PLANET");

    companion object {
        fun fromKey(key: String): CircularVisualizerType {
            return entries.find {
                it.key.equals(key, ignoreCase = true) || it.name.equals(
                    key,
                    ignoreCase = true
                )
            } ?: CRYSTAL_SONIC
        }
    }
}