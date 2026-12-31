package com.lastwave.app.ui.queue

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.R
import com.lastwave.app.data.music.YouTubeMusicTrack
import com.lastwave.app.playback.ListPlaybackState
import com.lastwave.app.ui.common.ArtworkImage
import com.lastwave.app.ui.common.ExpressiveGroupTrackRow
import com.lastwave.app.ui.common.ExpressiveHeader
import com.lastwave.app.ui.common.ExpressiveLoadingIndicator
import com.lastwave.app.ui.common.GlassHeaderLayout
import com.lastwave.app.ui.common.GroupGap
import com.lastwave.app.ui.common.adaptiveContentWidth
import com.lastwave.app.ui.common.groupPositionFor
import com.lastwave.app.ui.common.safeDrawingBottomPadding
import com.lastwave.app.ui.common.safeHorizontalContentPadding
import com.lastwave.app.ui.player.LocalMiniPlayerScrollClearance
import com.lastwave.app.ui.player.LocalMusicPlayer
import com.lastwave.app.ui.player.PlayingWaveBars

/**
 * The queue page of a Home section or of a music genre: the whole list of
 * tracks that section plays, with the "Riproduzione casuale" button on top.
 * Opening the section never starts playback by itself — the music only starts
 * when a row is tapped (from that track on) or the shuffle button is pressed.
 *
 * The page is generic on purpose: [SectionQueueViewModel] resolves the tracks
 * from the `source` (and `arg`) arguments of its route, so "Creato per te", "Di
 * tendenza", "Infinity" and every genre tile of "Generi Musicali" share this
 * one destination instead of four near-identical screens.
 */
@Composable
fun SectionQueueScreen(
    onBack: () -> Unit = {},
    viewModel: SectionQueueViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val musicPlayer = LocalMusicPlayer.current
    val playbackState by musicPlayer.listPlaybackState.collectAsStateWithLifecycle()
    val title = viewModel.title

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        GlassHeaderLayout(
            Modifier
                .fillMaxSize()
                .adaptiveContentWidth(maxWidth = 860.dp),
            header = { headerModifier, headerBackdrop ->
                ExpressiveHeader(
                    modifier = headerModifier,
                    backdrop = headerBackdrop,
                    title = title,
                    onBack = onBack,
                )
            },
        ) { headerInset ->
            Box(Modifier.fillMaxSize().safeHorizontalContentPadding()) {
                when {
                    state.isLoading -> Box(
                        modifier = Modifier.fillMaxSize().padding(top = headerInset),
                        contentAlignment = Alignment.Center,
                    ) {
                        ExpressiveLoadingIndicator()
                    }

                    state.tracks.isEmpty() -> EmptyQueueState(
                        failed = state.failed,
                        headerInset = headerInset,
                        onRetry = viewModel::load,
                    )

                    else -> QueueTrackList(
                        tracks = state.tracks,
                        title = title,
                        playbackState = playbackState,
                        headerInset = headerInset,
                        onShuffle = viewModel::shuffle,
                        onPlay = viewModel::play,
                    )
                }
            }
        }
    }
}

/** Nothing to show: the load failed (retry offered) or the section is empty. */
@Composable
private fun EmptyQueueState(
    failed: Boolean,
    headerInset: Dp,
    onRetry: () -> Unit,
) {
    Box(
        modifier = Modifier.fillMaxSize().padding(top = headerInset).padding(32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Filled.QueueMusic,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(44.dp),
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = stringResource(
                    if (failed) R.string.queue_load_failed else R.string.queue_empty,
                ),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            if (failed) {
                Spacer(Modifier.height(8.dp))
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.ly_retry))
                }
            }
        }
    }
}

/** "Riproduzione casuale" followed by the whole queue, row by row. */
@Composable
private fun QueueTrackList(
    tracks: List<YouTubeMusicTrack>,
    title: String,
    playbackState: ListPlaybackState,
    headerInset: Dp,
    onShuffle: () -> Unit,
    onPlay: (Int) -> Unit,
) {
    LazyColumn(
        contentPadding = PaddingValues(
            top = 12.dp + headerInset,
            bottom = 24.dp + LocalMiniPlayerScrollClearance.current + safeDrawingBottomPadding(),
        ),
        verticalArrangement = Arrangement.spacedBy(GroupGap),
        modifier = Modifier.fillMaxSize(),
    ) {
        item(key = "shuffle_play") {
            ShufflePlayButton(
                onClick = onShuffle,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        itemsIndexed(
            items = tracks,
            key = { index, track -> "${track.videoId}:$index" },
            contentType = { _, _ -> "queue_track" },
        ) { index, track ->
            val isPlayingThis = playbackState.isPlaying &&
                (playbackState.current?.videoId == track.videoId ||
                    (playbackState.current?.title.equals(track.title, ignoreCase = true) &&
                        playbackState.current?.artist.equals(track.artist, ignoreCase = true)))
            val subtitle = listOfNotNull(
                track.artist.takeIf(String::isNotBlank),
                track.album?.takeIf(String::isNotBlank),
            ).joinToString(" \u2022 ").ifBlank { title }

            ExpressiveGroupTrackRow(
                title = track.title,
                subtitle = subtitle,
                position = groupPositionFor(index, tracks.size),
                isPlaying = isPlayingThis,
                onClick = { onPlay(index) },
                modifier = Modifier.padding(horizontal = 16.dp),
                leading = {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    ) {
                        ArtworkImage(
                            name = track.title,
                            artist = track.artist,
                            embeddedUrl = track.artworkUrl,
                            fallbackIcon = Icons.Filled.MusicNote,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (isPlayingThis) {
                            PlayingWaveBars(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(2.dp)
                                    .size(24.dp, 18.dp),
                            )
                        }
                    }
                },
                trailing = {
                    track.durationSeconds?.takeIf { it > 0 }?.let { duration ->
                        Text(
                            text = "%d:%02d".format(duration / 60, duration % 60),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
            )
        }
    }
}

/** "Riproduzione casuale": the one action the queue page puts before the list. */
@Composable
private fun ShufflePlayButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = CircleShape,
    ) {
        Icon(
            imageVector = Icons.Filled.Shuffle,
            contentDescription = null,
            modifier = Modifier.size(20.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = stringResource(R.string.queue_shuffle_play),
            fontWeight = FontWeight.Bold,
        )
    }
}
