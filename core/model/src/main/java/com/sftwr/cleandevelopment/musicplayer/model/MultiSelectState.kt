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
     * Activates selection mode without selecting any initial ID.
     */
    fun enterSelectionMode(): MultiSelectState<K> {
        return copy(isSelectionMode = true)
    }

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
     * Retains selection mode active even if selectedIds becomes empty.
     */
    fun toggle(id: K): MultiSelectState<K> {
        val newSet = if (selectedIds.contains(id)) {
            selectedIds - id
        } else {
            selectedIds + id
        }
        return copy(
            selectedIds = newSet,
            isSelectionMode = isSelectionMode || newSet.isNotEmpty()
        )
    }

    /**
     * Toggles select all / deselect all for the provided list of visible IDs.
     * If all visible IDs are currently selected, clears visible selection while retaining selection mode active.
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
        return copy(
            selectedIds = newSet,
            isSelectionMode = isSelectionMode || newSet.isNotEmpty()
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
     * Updates selected IDs during drag-selection.
     * Retains selection mode active if it was already active or if new set is non-empty.
     */
    fun updateSelection(newSelectedIds: Set<K>): MultiSelectState<K> {
        return copy(
            selectedIds = newSelectedIds,
            isSelectionMode = isSelectionMode || newSelectedIds.isNotEmpty()
        )
    }

    /**
     * Prunes stale IDs that no longer exist in the underlying list.
     * Retains selection mode active if selection mode was active.
     */
    fun pruneStale(validIds: Collection<K>): MultiSelectState<K> {
        val validSet = validIds.toSet()
        val prunedSet = selectedIds.intersect(validSet)
        return copy(
            selectedIds = prunedSet,
            isSelectionMode = isSelectionMode
        )
    }
}
