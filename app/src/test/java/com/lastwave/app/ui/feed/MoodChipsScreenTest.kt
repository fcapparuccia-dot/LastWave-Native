package com.lastwave.app.ui.feed

import androidx.compose.ui.graphics.Color
import com.google.common.truth.Truth.assertThat
import com.lastwave.app.data.music.HomeChip
import org.junit.Test

class MoodChipsScreenTest {

    private fun chip(title: String, params: String? = null) = HomeChip(title = title, params = params)

    @Test
    fun allAndPodcastAreLeftOutOfTheTable() {
        val chips = listOf(
            chip("All"),
            chip("Podcasts", "podcasts-params"),
            chip("Attività fisica", "a"),
            chip("Podcast", "podcast-params"),
            chip("Energia", "b"),
        )
        assertThat(moodChips(chips).map { it.title })
            .containsExactly("Attività fisica", "Energia")
            .inOrder()
    }

    @Test
    fun exclusionsIgnoreCaseAndSurroundingSpaces() {
        val chips = listOf(chip("  all "), chip("PODCASTS"), chip("Podcast "), chip("Rilassarsi", "r"))
        assertThat(moodChips(chips).map { it.title }).containsExactly("Rilassarsi")
    }

    @Test
    fun blankAndRepeatedEntriesAreDroppedKeepingTheOrderAndTheParams() {
        val chips = listOf(
            chip("Energia", "first"),
            chip(" "),
            chip(""),
            chip("Energia", "second"),
            chip("Attività fisica", "a"),
        )
        val result = moodChips(chips)
        assertThat(result.map { it.title }).containsExactly("Energia", "Attività fisica").inOrder()
        assertThat(result.first().params).isEqualTo("first")
    }

    @Test
    fun everyTileOfTheSameTableGetsItsOwnColour() {
        for (count in listOf(1, 2, 3, 7, 12, 20)) {
            val colours = (0 until count).map { chipGridColor(it, count) }
            assertThat(colours.distinct()).hasSize(count)
        }
    }

    @Test
    fun tileColoursAreStable() {
        assertThat(chipGridColor(3, 8)).isEqualTo(chipGridColor(3, 8))
    }

    @Test
    fun theLabelReachesTheMinimumContrastOnEveryTile() {
        for (count in listOf(1, 2, 3, 7, 12, 20)) {
            for (index in 0 until count) {
                val tile = chipGridColor(index, count)
                val label = chipGridContent(tile)
                assertThat(contrastRatio(label, tile)).isAtLeast(CHIP_TILE_MIN_CONTRAST)
                assertThat(label).isAnyOf(Color.White, Color(0xFF12161C))
            }
        }
    }
}
