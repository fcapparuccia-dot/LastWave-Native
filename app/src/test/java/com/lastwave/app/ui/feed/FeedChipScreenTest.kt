package com.lastwave.app.ui.feed

import com.google.common.truth.Truth.assertThat
import com.lastwave.app.data.music.HomeChip
import com.lastwave.app.data.music.isPodcastChip
import com.lastwave.app.data.music.isPodcastChipTitle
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
    fun podcastChipFallsBackUnderTheSingularTitleToo() {
        // YouTube Music lists the chip as "Podcast" in some locales: the tile
        // has to reach the same podcast page the chip row opened there.
        assertThat(fallbackHomeChip("Podcast")?.title).isEqualTo("Podcasts")
        assertThat(fallbackHomeChip("Podcast")?.params).isEqualTo("ggMPOg1mZWVkX3BvZGNhc3Rz")
        assertThat(fallbackHomeChip(" PODCAST ")?.params).isEqualTo("ggMPOg1mZWVkX3BvZGNhc3Rz")
    }

    @Test
    fun theListedPodcastChipIsFoundUnderEitherSpelling() {
        val listedSingular = HomeChip(title = "Podcast", params = "singular", browseId = "FEmusic_home")
        assertThat(resolveHomeChip("Podcasts", listOf(listedSingular), chipParams = "route-params"))
            .isEqualTo(listedSingular)

        val listedPlural = HomeChip(title = "Podcasts", params = "plural", browseId = "FEmusic_home")
        assertThat(resolveHomeChip("Podcast", listOf(listedPlural), chipParams = "route-params"))
            .isEqualTo(listedPlural)
    }

    @Test
    fun theExactTitleWinsWhenTheRowListsBothSpellings() {
        val singular = HomeChip(title = "Podcast", params = "singular")
        val plural = HomeChip(title = "Podcasts", params = "plural")
        val listed = listOf(singular, plural)
        assertThat(resolveHomeChip("Podcasts", listed, chipParams = "")).isEqualTo(plural)
        assertThat(resolveHomeChip("Podcast", listed, chipParams = "")).isEqualTo(singular)
    }

    @Test
    fun theRouteParamsStillWinOverThePodcastFallback() {
        val chip = resolveHomeChip("Podcast", emptyList(), chipParams = "route-params")
        assertThat(chip?.title).isEqualTo("Podcast")
        assertThat(chip?.params).isEqualTo("route-params")
    }

    @Test
    fun podcastChipTitleAcceptsBothSpellings() {
        assertThat(isPodcastChipTitle("Podcast")).isTrue()
        assertThat(isPodcastChipTitle("Podcasts")).isTrue()
        assertThat(isPodcastChipTitle("  PODCASTS ")).isTrue()
        assertThat(isPodcastChipTitle("Podcaster")).isFalse()
        assertThat(isPodcastChipTitle("All")).isFalse()
        assertThat(isPodcastChipTitle("")).isFalse()
        assertThat(isPodcastChipTitle(null)).isFalse()
    }

    @Test
    fun podcastChipIsFoundByItsParamsWhateverItsTitle() {
        // YouTube Music can name the chip in a way none of the known spellings
        // covers: its params still say it is the podcast feed.
        val listed = HomeChip(title = "Ascolti", params = "ggMPOg1mZWVkX3BvZGNhc3Rz", browseId = "FEmusic_home")
        assertThat(resolveHomeChip("Podcasts", listOf(listed), chipParams = "")).isEqualTo(listed)
        assertThat(isPodcastChip(listed)).isTrue()
    }

    @Test
    fun podcastChipTitleIgnoresAccents() {
        assertThat(isPodcastChipTitle("Pódcast")).isTrue()
        assertThat(isPodcastChipTitle("PÓDCASTS")).isTrue()
        assertThat(fallbackHomeChip("Pódcast")?.params).isEqualTo("ggMPOg1mZWVkX3BvZGNhc3Rz")
        assertThat(isPodcastChipTitle("I miei podcast")).isFalse()
    }

    @Test
    fun podcastChipMatchesItsTitleOrItsParams() {
        assertThat(isPodcastChip(HomeChip(title = "Podcast"))).isTrue()
        assertThat(isPodcastChip(HomeChip(title = "Qualcosa", params = "ggMPOg1mZWVkX3BvZGNhc3Rz"))).isTrue()
        assertThat(isPodcastChip(HomeChip(title = "Qualcosa", params = "  ggMPOg1mZWVkX3BvZGNhc3Rz "))).isTrue()
        assertThat(isPodcastChip(HomeChip(title = "Energia", params = "ggMPOg1mZWVkX3Nvbmdz"))).isFalse()
        assertThat(isPodcastChip(HomeChip(title = "Podcasts", params = "altro"))).isTrue()
        assertThat(isPodcastChip(null)).isFalse()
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
