package com.sftwr.cleandevelopment.musicplayer.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MultiSelectStateTest {

    @Test
    fun `enterSelectionMode sets isSelectionMode true and adds initial ID`() {
        val state = MultiSelectState<String>()
        val newState = state.enterSelectionMode("song_1")

        assertTrue(newState.isSelectionMode)
        assertTrue(newState.isSelected("song_1"))
        assertEquals(1, newState.selectedCount)
    }

    @Test
    fun `toggle adds item when not present`() {
        val state = MultiSelectState<String>().enterSelectionMode("song_1")
        val newState = state.toggle("song_2")

        assertTrue(newState.isSelectionMode)
        assertTrue(newState.isSelected("song_1"))
        assertTrue(newState.isSelected("song_2"))
        assertEquals(2, newState.selectedCount)
    }

    @Test
    fun `toggle removes item when present and exits selection mode if empty`() {
        val state = MultiSelectState<String>().enterSelectionMode("song_1")
        val newState = state.toggle("song_1")

        assertFalse(newState.isSelectionMode)
        assertFalse(newState.isSelected("song_1"))
        assertEquals(0, newState.selectedCount)
    }

    @Test
    fun `toggleSelectAll selects all visible items if not all selected`() {
        val visibleIds = listOf("song_1", "song_2", "song_3")
        val state = MultiSelectState<String>().enterSelectionMode("song_1")
        val newState = state.toggleSelectAll(visibleIds)

        assertTrue(newState.isSelectionMode)
        assertEquals(3, newState.selectedCount)
        assertTrue(newState.selectedIds.containsAll(visibleIds))
    }

    @Test
    fun `toggleSelectAll deselects all visible items if all visible are selected`() {
        val visibleIds = listOf("song_1", "song_2")
        val state = MultiSelectState<String>()
            .enterSelectionMode("song_1")
            .toggle("song_2")
        val newState = state.toggleSelectAll(visibleIds)

        assertFalse(newState.isSelectionMode)
        assertEquals(0, newState.selectedCount)
    }

    @Test
    fun `clear resets selectedIds and exits selection mode`() {
        val state = MultiSelectState<String>()
            .enterSelectionMode("song_1")
            .toggle("song_2")
        val newState = state.clear()

        assertFalse(newState.isSelectionMode)
        assertEquals(0, newState.selectedCount)
    }

    @Test
    fun `pruneStale removes IDs no longer present in valid list`() {
        val state = MultiSelectState<String>()
            .enterSelectionMode("song_1")
            .toggle("song_2")
            .toggle("song_3")

        val validIds = listOf("song_1", "song_3")
        val newState = state.pruneStale(validIds)

        assertTrue(newState.isSelectionMode)
        assertEquals(2, newState.selectedCount)
        assertTrue(newState.isSelected("song_1"))
        assertFalse(newState.isSelected("song_2"))
        assertTrue(newState.isSelected("song_3"))
    }
}
