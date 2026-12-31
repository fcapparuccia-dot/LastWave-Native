package com.lastwave.app.playback

import androidx.media3.common.C
import androidx.media3.common.Player
import com.google.common.truth.Truth.assertThat
import io.mockk.mockk
import org.junit.Test

/** La coda FM è l'elenco delle preferite: lo skip la percorre in ordine e ricomincia. */
class RadioStationSkipTest {

    private val player = mockk<MusicPlayer>(relaxed = true)

    private val stations = listOf("a", "b", "c").map { uuid ->
        PlayableTrack(
            title = "Radio $uuid",
            artist = "FM",
            playbackUrl = "https://stream.example.com/$uuid",
            radioStationUuid = uuid,
        )
    }

    private fun stateAt(index: Int, shuffle: Boolean = false, repeatMode: Int = Player.REPEAT_MODE_OFF) =
        MusicPlayerState(
            current = stations[index],
            queue = stations,
            currentIndex = index,
            shuffleEnabled = shuffle,
            repeatMode = repeatMode,
        )

    @Test
    fun nextStationWalksTheFavouritesAndWrapsAtTheEnd() {
        assertThat(player.nextQueueIndex(stateAt(0), wrap = true, sequential = true)).isEqualTo(1)
        assertThat(player.nextQueueIndex(stateAt(2), wrap = true, sequential = true)).isEqualTo(0)
    }

    @Test
    fun shuffleDoesNotScrambleTheStationOrder() {
        assertThat(player.nextQueueIndex(stateAt(0, shuffle = true), wrap = true, sequential = true)).isEqualTo(1)
    }

    @Test
    fun previousStationWalksBackAndWrapsToTheLastOne() {
        assertThat(player.previousQueueIndex(stateAt(2), wrap = true)).isEqualTo(1)
        assertThat(player.previousQueueIndex(stateAt(0), wrap = true)).isEqualTo(2)
    }

    @Test
    fun aSongQueueWithoutRepeatAllStillDoesNotWrap() {
        assertThat(player.previousQueueIndex(stateAt(0))).isEqualTo(C.INDEX_UNSET)
        assertThat(player.previousQueueIndex(stateAt(0, repeatMode = Player.REPEAT_MODE_ALL))).isEqualTo(2)
    }
}
