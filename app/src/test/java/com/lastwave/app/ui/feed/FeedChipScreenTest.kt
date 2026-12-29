package com.lastwave.app.ui.feed

import com.google.common.truth.Truth.assertThat
import com.lastwave.app.data.music.HomeChip
import org.junit.Test

class FeedChipScreenTest {

    @Test
    fun podcastChipFallsBackToTheYouTubeMusicFeedParams() {
        val chip = fallbackHomeChip("Podcasts")
        assertThat(chip?.title).isEqualTo("Podcasts")
        assertThat(chip?.params).isEqualTo("ggMPOg1mZWVkX3BvZGNhc3Rz")
    }

    @Test
    fun podcastChipMatchIgnoresCaseAndSurroundingSpaces() {
        assertThat(fallbackHomeChip("podcasts")?.params).isEqualTo("ggMPOg1mZWVkX3BvZGNhc3Rz")
        assertThat(fallbackHomeChip("  Podcasts ")?.params).isEqualTo("ggMPOg1mZWVkX3BvZGNhc3Rz")
    }

    @Test
    fun otherChipsHaveNoFallback() {
        assertThat(fallbackHomeChip("Energia")).isNull()
        assertThat(fallbackHomeChip("Attività fisica")).isNull()
        assertThat(fallbackHomeChip("")).isNull()
    }

    @Test
    fun theListedChipWinsOverTheParamsOfTheRoute() {
        val listed = HomeChip(title = "Energia", params = "listed", browseId = "FEmusic_moods_and_genres")
        val chip = resolveHomeChip("energia", listOf(listed), chipParams = "stale")
        assertThat(chip).isEqualTo(listed)
    }

    @Test
    fun theChipOfTheTableIsFoundEvenWhenTheRowNoLongerListsIt() {
        val chip = resolveHomeChip("Attività fisica", emptyList(), chipParams = "chips-params")
        assertThat(chip?.title).isEqualTo("Attività fisica")
        assertThat(chip?.params).isEqualTo("chips-params")
    }

    @Test
    fun blankRouteParamsAreIgnored() {
        assertThat(resolveHomeChip("Energia", emptyList(), chipParams = "  ")).isNull()
        assertThat(resolveHomeChip("Podcasts", emptyList(), chipParams = "")?.params)
            .isEqualTo("ggMPOg1mZWVkX3BvZGNhc3Rz")
    }
}
