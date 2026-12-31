package com.lastwave.app.ui.genres

import com.google.common.truth.Truth.assertThat
import com.lastwave.app.data.music.musicGenres
import org.junit.Test

class MusicGenresTest {

    @Test
    fun theTwelveGenresOfTheOldHomeAreListedInOrder() {
        assertThat(musicGenres.map { it.label }).isEqualTo(
            listOf(
                "Pop", "Rock", "Hip Hop", "Indie", "Electronic", "R&B",
                "Metal", "Jazz", "Classical", "Lo Fi", "Country", "Alternative",
            ),
        )
    }

    @Test
    fun everyGenreHasItsOwnNonBlankTag() {
        assertThat(musicGenres.none { it.label.isBlank() || it.tag.isBlank() }).isTrue()
        assertThat(musicGenres.map { it.tag }.distinct()).hasSize(musicGenres.size)
    }

    @Test
    fun tagsAreLowercaseSoLastFmFindsThem() {
        assertThat(musicGenres.all { it.tag == it.tag.lowercase() }).isTrue()
    }

    @Test
    fun theTagsOfTheGenresWhoseNameIsNotTheirTag() {
        val byLabel = musicGenres.associate { it.label to it.tag }
        assertThat(byLabel["Hip Hop"]).isEqualTo("hip-hop")
        assertThat(byLabel["Lo Fi"]).isEqualTo("lo-fi")
        assertThat(byLabel["R&B"]).isEqualTo("r&b")
    }
}
