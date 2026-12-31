package com.lastwave.app.playback

import com.google.common.truth.Truth.assertThat
import com.lastwave.app.data.radio.RadioFavorite
import org.junit.Test

class RadioStationQueueTest {

    private fun favorite(uuid: String, name: String = "Stazione $uuid") = RadioFavorite(
        stationUuid = uuid,
        name = name,
        genre = "news",
        countryCode = "IT",
        streamUrl = "https://stream.example.com/$uuid",
        mimeType = "audio/mpeg",
    )

    @Test
    fun aHeartedStationOpensTheFavouriteQueueAtItsOwnSlot() {
        val favorites = listOf(favorite("a"), favorite("b"), favorite("c"))

        val selection = RadioStationQueue.build(favorites[1].toPlayableTrack(), favorites)

        assertThat(selection.tracks.map { it.radioStationUuid }).containsExactly("a", "b", "c").inOrder()
        assertThat(selection.startIndex).isEqualTo(1)
    }

    @Test
    fun aStationWithoutHeartLeadsAndTheFavouritesFollow() {
        val favorites = listOf(favorite("a"), favorite("b"))
        val direct = favorite("zzz", name = "Radio Zeta").toPlayableTrack()

        val selection = RadioStationQueue.build(direct, favorites)

        assertThat(selection.tracks.map { it.radioStationUuid }).containsExactly("zzz", "a", "b").inOrder()
        assertThat(selection.startIndex).isEqualTo(0)
    }

    @Test
    fun duplicateFavouritesCollapseIntoOneStation() {
        val favorites = listOf(favorite("a"), favorite("a"), favorite("b"))

        val selection = RadioStationQueue.build(favorites[2].toPlayableTrack(), favorites)

        assertThat(selection.tracks.map { it.radioStationUuid }).containsExactly("a", "b").inOrder()
        assertThat(selection.startIndex).isEqualTo(1)
    }

    @Test
    fun withNoFavouritesTheStationPlaysAlone() {
        val station = favorite("a").toPlayableTrack()

        val selection = RadioStationQueue.build(station, emptyList())

        assertThat(selection.tracks).containsExactly(station)
        assertThat(selection.startIndex).isEqualTo(0)
    }

    @Test
    fun everyQueueEntryKeepsItsOwnStreamSoTheSkipHasSomethingToPlay() {
        val favorites = listOf(favorite("a"), favorite("b"))

        val selection = RadioStationQueue.build(favorites[0].toPlayableTrack(), favorites)

        assertThat(selection.tracks.map { it.playbackUrl })
            .containsExactly("https://stream.example.com/a", "https://stream.example.com/b").inOrder()
        assertThat(selection.tracks.all { it.isRadioStation() }).isTrue()
    }
}
