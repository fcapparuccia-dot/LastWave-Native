package com.lastwave.app.data.radio

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class RadioFavoriteSearchTest {

    private val favorite = RadioFavorite(
        stationUuid = "uuid-1",
        name = "Radio Italia",
        genre = "Pop",
        countryCode = "IT",
        streamUrl = "https://example.com/stream",
    )

    @Test
    fun aBlankQueryKeepsEveryFavorite() {
        assertThat(favorite.matchesSearch("")).isTrue()
        assertThat(favorite.matchesSearch("   ")).isTrue()
    }

    @Test
    fun nameGenreAndCountryMatchIgnoringCase() {
        assertThat(favorite.matchesSearch("italia")).isTrue()
        assertThat(favorite.matchesSearch("RADIO")).isTrue()
        assertThat(favorite.matchesSearch("pop")).isTrue()
        assertThat(favorite.matchesSearch("it")).isTrue()
        assertThat(favorite.matchesSearch("jazz")).isFalse()
    }

    @Test
    fun theCountryOfTheSubtitleIsTheSavedCode() {
        assertThat(favorite.locationDisplay).isEqualTo("IT")
        assertThat(favorite.copy(countryCode = null).locationDisplay).isEmpty()
    }
}
