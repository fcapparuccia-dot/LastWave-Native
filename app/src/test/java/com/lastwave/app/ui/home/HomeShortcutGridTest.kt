package com.lastwave.app.ui.home

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class HomeShortcutGridTest {

    @Test
    fun tenShortcutsFillThreeRowsAndLeaveTheLastTwoSlotsOpen() {
        val rows = homeShortcutGridRows(10)
        assertThat(rows).hasSize(4)
        assertThat(rows[0]).isEqualTo(listOf(0, 1, 2))
        assertThat(rows[1]).isEqualTo(listOf(3, 4, 5))
        assertThat(rows[2]).isEqualTo(listOf(6, 7, 8))
        // The tenth tile ("Generi Mood") sits in the first slot of the fourth
        // row, right under "Ascoltati di recente"; the two slots beside it stay
        // empty, in the size of a tile each, for the shortcuts that may come.
        assertThat(rows[3]).isEqualTo(listOf(9, null, null))
    }

    @Test
    fun everyRowCarriesThreeSlotsWhateverTheShortcutCount() {
        for (count in 1..12) {
            val rows = homeShortcutGridRows(count)
            assertThat(rows).hasSize((count + HomeShortcutColumns - 1) / HomeShortcutColumns)
            rows.forEach { row -> assertThat(row).hasSize(HomeShortcutColumns) }
            assertThat(rows.flatten().filterNotNull()).isEqualTo((0 until count).toList())
        }
    }

    @Test
    fun theGridStillHasFourRowsForTheTilesItDrawsToday() {
        assertThat(homeShortcutGridRows(10)).hasSize(HomeShortcutRows)
    }

    @Test
    fun noShortcutMeansNoRows() {
        assertThat(homeShortcutGridRows(0)).isEmpty()
        assertThat(homeShortcutGridRows(-3)).isEmpty()
    }
}
