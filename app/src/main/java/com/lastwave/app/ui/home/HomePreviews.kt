package com.lastwave.app.ui.home

import android.content.res.Configuration
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.lastwave.app.playback.PlayableTrack
import java.time.LocalDate

/**
 * Preview-only sample track: 48 dp artwork falls back to the placeholder because
 * [PlayerArtwork] gets no URL here.
 */
private val previewTrack = PlayableTrack(
    title = "Naal Naal Ve",
    artist = "Darshan Raval & Suvarna Tiwari",
)

private val previewLongTrack = PlayableTrack(
    title = "Late night discoveries and songs for the long way home",
    artist = "Various Artists",
)

@Composable
private fun HomePreviewFrame(dark: Boolean = true, content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (dark) darkColorScheme() else lightColorScheme()) {
        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            content()
        }
    }
}

/**
 * The Home column in the order [HomeTabScreen] draws it: greeting and date,
 * then the grid taking the height left by `weight(1f)`, then the last-track bar
 * 20 dp below. Uses the real [HomeShortcutGrid] and [HomeResumeBar] with
 * preview-only data, so it needs neither Hilt nor the player.
 *
 * [scrollGrid] is the short-screen branch: the four 96 dp rows do not fit, so
 * the grid is laid out at [HomeShortcutTileMinHeight] and scrolls.
 */
@Composable
private fun HomePreviewLayout(
    dark: Boolean = true,
    track: PlayableTrack? = previewTrack,
    isPlaying: Boolean = false,
    scrollGrid: Boolean = false,
) {
    HomePreviewFrame(dark) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(start = 16.dp, end = 16.dp, top = 24.dp, bottom = 16.dp),
        ) {
            Text(
                text = stringResource(greetingRes(20)),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = todayLabel(LocalDate.of(2026, 12, 29)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            if (scrollGrid) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                ) {
                    HomeShortcutGrid(onShortcutClick = {}, fillHeight = false)
                }
            } else {
                HomeShortcutGrid(
                    onShortcutClick = {},
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                )
            }
            if (track != null) {
                Spacer(Modifier.height(20.dp))
                HomeResumeBar(
                    track = track,
                    isPlaying = isPlaying,
                    onPlayClick = {},
                    onSkipClick = {},
                    backdrop = null,
                )
            }
        }
    }
}

@Preview(name = "Home • dark • paused", widthDp = 362, heightDp = 640, showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun HomeDarkPreview() = HomePreviewLayout()

@Preview(
    name = "Home • light • paused",
    widthDp = 362,
    heightDp = 640,
    uiMode = Configuration.UI_MODE_NIGHT_NO,
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
)
@Composable
private fun HomeLightPreview() = HomePreviewLayout(dark = false)

@Preview(name = "Home • playing", widthDp = 362, heightDp = 640, showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun HomePlayingPreview() = HomePreviewLayout(isPlaying = true)

@Preview(name = "Home • two-line title", widthDp = 362, heightDp = 640, showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun HomeLongTitlePreview() = HomePreviewLayout(track = previewLongTrack)

@Preview(name = "Home • no last track", widthDp = 362, heightDp = 640, showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun HomeNoTrackPreview() = HomePreviewLayout(track = null)

@Preview(name = "Home • short screen (scrolling grid)", widthDp = 362, heightDp = 420, showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun HomeShortScreenPreview() = HomePreviewLayout(scrollGrid = true)

@Preview(name = "Home • large font", widthDp = 362, heightDp = 640, fontScale = 1.3f, showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun HomeLargeFontPreview() = HomePreviewLayout()

@Preview(name = "Home • RTL", widthDp = 362, heightDp = 640, showBackground = true, backgroundColor = 0xFF121212)
@Composable
private fun HomeRtlPreview() {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        HomePreviewLayout()
    }
}
