package com.sftwr.cleandevelopment.musicplayer.model

/**
 * Generic, immutable state holder for multi-selection tracking.
 * Free of Compose and Android SDK dependencies.
 */
data class MultiSelectState<K>(
    val selectedIds: Set<K> = emptySet(),
    val isSelectionMode: Boolean = false
) {
    val selectedCount: Int get() = selectedIds.size

    val isNoneSelected: Boolean get() = selectedIds.isEmpty()

    fun isSelected(id: K): Boolean = selectedIds.contains(id)

    /**
     * Activates selection mode and selects initial ID on long-press.
     */
    fun enterSelectionMode(initialId: K): MultiSelectState<K> {
        return copy(
            selectedIds = selectedIds + initialId,
            isSelectionMode = true
        )
    }

    /**
     * Single tap toggle in selection mode.
     * If deselecting the last item, exits selection mode.
     */
    fun toggle(id: K): MultiSelectState<K> {
        val newSet = if (selectedIds.contains(id)) {
            selectedIds - id
        } else {
            selectedIds + id
        }
        val newMode = newSet.isNotEmpty()
        return copy(
            selectedIds = newSet,
            isSelectionMode = newMode
        )
    }

    /**
     * Toggles select all / deselect all for the provided list of visible IDs.
     * If all visible IDs are currently selected, clears visible selection.
     * Otherwise, selects all visible IDs.
     */
    fun toggleSelectAll(visibleIds: Collection<K>): MultiSelectState<K> {
        val visibleSet = visibleIds.toSet()
        if (visibleSet.isEmpty()) return this

        val isAllVisibleSelected = visibleSet.all { selectedIds.contains(it) }
        val newSet = if (isAllVisibleSelected) {
            selectedIds - visibleSet
        } else {
            selectedIds + visibleSet
        }
        val newMode = newSet.isNotEmpty()
        return copy(
            selectedIds = newSet,
            isSelectionMode = newMode
        )
    }

    /**
     * Exits selection mode and clears all selected IDs.
     */
    fun clear(): MultiSelectState<K> {
        return copy(
            selectedIds = emptySet(),
            isSelectionMode = false
        )
    }

    /**
     * Prunes stale IDs that no longer exist in the underlying list.
     */
    fun pruneStale(validIds: Collection<K>): MultiSelectState<K> {
        val validSet = validIds.toSet()
        val prunedSet = selectedIds.intersect(validSet)
        val newMode = prunedSet.isNotEmpty() && isSelectionMode
        return copy(
            selectedIds = prunedSet,
            isSelectionMode = newMode
        )
    }
}
