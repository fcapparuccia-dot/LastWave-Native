package com.lastwave.app.ui.queue

import androidx.compose.runtime.Immutable
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lastwave.app.data.feed.FeedData
import com.lastwave.app.data.feed.FeedRepository
import com.lastwave.app.data.generate.GeneratedTrack
import com.lastwave.app.data.generate.GenresRepository
import com.lastwave.app.data.generate.youtubeVideoIdOrNull
import com.lastwave.app.data.music.InnerTubeMusicApi
import com.lastwave.app.data.music.YouTubeMusicTrack
import com.lastwave.app.playback.MusicPlayer
import com.lastwave.app.playback.PlayableTrack
import com.lastwave.app.ui.feed.feedQuickPicks
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * The sections that open a queue page instead of starting playback straight
 * away: the Home grid's "Creato per te", "Di tendenza" and "Infinity" tiles and
 * the genre tiles of "Generi Musicali". Each value is the `source` argument of
 * `Screen.SectionQueue`; [GENRE] also reads `arg` (the Last.fm tag of the genre)
 * while [MY_MIX] reads the playlist id of the user's mix.
 */
object QueueSources {
    const val MY_MIX = "my_mix"
    const val CHARTS = "charts"
    const val INFINITY = "infinity"
    const val GENRE = "genre"
}

@Immutable
data class SectionQueueUiState(
    val isLoading: Boolean = true,
    val tracks: List<YouTubeMusicTrack> = emptyList(),
    val failed: Boolean = false,
)

/**
 * Builds the track list behind a section queue page and plays it — in order
 * from the tapped row, or shuffled by the page's "Riproduzione casuale" button.
 *
 * The sources reuse what the app already knows so the page never plays a
 * different queue than the tile it was opened from:
 *
 *  - `my_mix`: the tracks of the user's My Mix playlist (the same playlist id
 *    the Home feed carries), falling back to the recent/liked/quick-pick pool
 *    the old "My Mix" tile played;
 *  - `charts`: the charts of the cached Home feed, fetched again when the Home
 *    has not loaded yet;
 *  - `infinity`: the infinite radio pool (quick picks, liked songs, fresh
 *    finds) the "Infinity" tile used to start at random, now shown first;
 *  - `genre`: a genre mix from the tag passed as `arg`, complemented by a
 *    YouTube Music search of the title, so the page still fills when Last.fm is
 *    not configured.
 */
@HiltViewModel
class SectionQueueViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val feedRepository: FeedRepository,
    private val innerTube: InnerTubeMusicApi,
    private val genresRepository: GenresRepository,
    private val musicPlayer: MusicPlayer,
) : ViewModel() {

    private val source: String = savedStateHandle.get<String>("source").orEmpty()
    private val argument: String = savedStateHandle.get<String>("arg").orEmpty()
    val title: String = savedStateHandle.get<String>("title").orEmpty()

    private val _uiState = MutableStateFlow(SectionQueueUiState())
    val uiState: StateFlow<SectionQueueUiState> = _uiState.asStateFlow()

    private var loadJob: Job? = null

    init {
        load()
    }

    /** Loads the queue; the page's retry button calls it again after a failure. */
    fun load() {
        loadJob?.cancel()
        _uiState.value = SectionQueueUiState(isLoading = true)
        val currentSource = source
        val currentArgument = argument
        val currentTitle = title
        loadJob = viewModelScope.launch {
            var failed = false
            val tracks = try {
                resolveTracks(currentSource, currentArgument, currentTitle)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (_: Exception) {
                failed = true
                emptyList()
            }
            _uiState.value = SectionQueueUiState(
                isLoading = false,
                tracks = tracks.distinctBy { it.videoId.ifBlank { "${it.title}|${it.artist}".lowercase() } },
                failed = failed,
            )
        }
    }

    /** Plays the page's queue from [index], the way tapping a row does. */
    fun play(index: Int) {
        val tracks = _uiState.value.tracks
        if (tracks.isEmpty() || index !in tracks.indices) return
        musicPlayer.playQueue(
            tracks = tracks.map { it.toPlayableTrack() },
            startIndex = index,
            sourceLabel = label(),
            enableRadioContinuation = true,
        )
    }

    /** "Riproduzione casuale": the same queue, shuffled by the player. */
    fun shuffle() {
        val tracks = _uiState.value.tracks
        if (tracks.isEmpty()) return
        musicPlayer.playQueue(
            tracks = tracks.map { it.toPlayableTrack() },
            startIndex = 0,
            sourceLabel = label(),
            startShuffled = true,
            enableRadioContinuation = true,
        )
    }

    private fun label(): String = title.ifBlank { "Queue" }

    private suspend fun resolveTracks(source: String, argument: String, title: String): List<YouTubeMusicTrack> =
        when (source) {
            QueueSources.MY_MIX -> myMixTracks(argument)
            QueueSources.CHARTS -> chartsTracks()
            QueueSources.INFINITY -> infinityTracks()
            QueueSources.GENRE -> genreTracks(tag = argument, label = title)
            else -> emptyList()
        }

    private suspend fun myMixTracks(playlistId: String): List<YouTubeMusicTrack> {
        val feed = feedRepository.getCachedFeed()
        val id = playlistId.ifBlank { myMixTile(feed)?.playlistId.orEmpty() }
        if (id.isNotBlank()) {
            val tracks = orNull { innerTube.fetchPlaylist(id, maxTracks = 100) }?.tracks.orEmpty()
            if (tracks.isNotEmpty()) return tracks
        }
        return if (feed != null) {
            (feed.ytRecentSongs + feed.ytLikedSongs + feed.quickPicks).distinctBy { it.videoId }
        } else {
            val taste = orNull { innerTube.fetchTasteSignals(recentLimit = 30, likedLimit = 30, feedLimit = 30) }
            (taste?.recentTracks.orEmpty() + taste?.likedTracks.orEmpty() + taste?.feedTracks.orEmpty())
                .distinctBy { it.videoId }
        }
    }

    private suspend fun chartsTracks(): List<YouTubeMusicTrack> {
        val cached = feedRepository.getCachedFeed()?.charts.orEmpty()
        if (cached.isNotEmpty()) return cached
        return orNull { innerTube.fetchCharts() }.orEmpty()
    }

    private suspend fun infinityTracks(): List<YouTubeMusicTrack> {
        val feed = feedRepository.getCachedFeed()
        val cached = feed
            ?.let { (feedQuickPicks(it) + it.ytLikedSongs + it.freshFinds).distinctBy { track -> track.videoId } }
            .orEmpty()
        if (cached.isNotEmpty()) return cached
        val taste = orNull { innerTube.fetchTasteSignals(recentLimit = 30, likedLimit = 30, feedLimit = 30) }
        return (taste?.likedTracks.orEmpty() + taste?.recentTracks.orEmpty() + taste?.feedTracks.orEmpty())
            .distinctBy { it.videoId }
    }

    private suspend fun genreTracks(tag: String, label: String): List<YouTubeMusicTrack> = coroutineScope {
        val query = label.ifBlank { tag }
        val lastFm = async { orNull { genresRepository.discoverMore(tag) }.orEmpty() }
        val search = async {
            orNull { innerTube.searchSongs("$query songs", limit = 30, prefetchStreams = false) }.orEmpty()
        }
        val fromLastFm = lastFm.await().map { it.toYouTubeMusicTrack() }
        val fromSearch = search.await()
        (fromLastFm + fromSearch)
            .filter { it.title.isNotBlank() && it.artist.isNotBlank() }
            .distinctBy { it.videoId.ifBlank { "${it.title}|${it.artist}".lowercase() } }
            .take(GENRE_QUEUE_LIMIT)
    }

    private fun myMixTile(feed: FeedData?) = feed?.quickTiles?.firstOrNull {
        it.collection == "my_mix" || it.title.equals("My Mix", ignoreCase = true)
    }

    private suspend fun <T> orNull(block: suspend () -> T): T? = try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        null
    }

    private fun GeneratedTrack.toYouTubeMusicTrack() = YouTubeMusicTrack(
        videoId = youtubeVideoIdOrNull().orEmpty(),
        title = name,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        durationSeconds = durationMs?.takeIf { it > 0L }?.let { (it / 1_000L).toInt() },
    )

    private fun YouTubeMusicTrack.toPlayableTrack() = PlayableTrack(
        title = title,
        artist = artist,
        album = album,
        artworkUrl = artworkUrl,
        videoId = videoId.takeIf(String::isNotBlank),
        durationMs = durationSeconds?.takeIf { it > 0 }?.times(1_000L),
    )

    private companion object {
        /** A genre mixes well into a queue this long; more would only be a list. */
        const val GENRE_QUEUE_LIMIT = 60
    }
}
