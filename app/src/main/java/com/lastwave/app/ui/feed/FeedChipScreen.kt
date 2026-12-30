package com.lastwave.app.ui.feed

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.data.music.HomeChip
import com.lastwave.app.data.music.isPodcastChip
import com.lastwave.app.data.music.isPodcastChipTitle
import com.lastwave.app.data.music.podcastHomeChip

/**
 * The podcast sub-menu of the pre-grid Home: the feed opened straight on one
 * YouTube Music condition chip ([chipTitle], the podcast one for the Home
 * grid's "Podcast" tile), with the chip row itself hidden so only that chip's
 * content is shown — the same shelves and podcast hero tapping the chip used
 * to show, without the All/Podcast/Attività fisica row.
 *
 * [chipTitle] is selected on the first composition — from the chip row's own
 * chips when the feed already has them and from [fallbackHomeChip] when it has
 * not, so the chip's page starts loading at once instead of the old Home being
 * on screen while the feed answers (see [resolveHomeChip]; [chipParams] is the
 * chip's own params, passed by the "Mood e generi" table so the chip is still
 * found when the row no longer lists that title). [FeedViewModel.openChip] pins
 * the chip, so the feed load that follows cannot drop it. The back arrow (or the
 * back gesture, since [FeedScreen] is hosted with `onBack`) returns to the
 * previous screen instead of only dropping the chip.
 */
@Composable
fun FeedChipScreen(
    chipTitle: String,
    onBack: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenFeedPlaylist: (String) -> Unit,
    onOpenGenres: () -> Unit = {},
    onOpenPlaylist: (Long) -> Unit = {},
    onOpenGenerator: () -> Unit = {},
    onOpenFriends: () -> Unit = {},
    onOpenDownloads: () -> Unit = {},
    onOpenFriendProfile: (username: String, displayName: String?, avatarUrl: String?) -> Unit = { _, _, _ -> },
    onOpenNewReleases: () -> Unit = {},
    onOpenPodcasts: () -> Unit = {},
    onOpenPodcastShow: (String) -> Unit = {},
    onOpenYouTubeLogin: () -> Unit = {},
    onOpenRadioFm: () -> Unit = {},
    chipParams: String? = null,
    viewModel: FeedViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    // The chip is asked for on the first composition: from the chip row's own
    // chips when the feed already has them (the cached feed answers before the
    // page is drawn) and from the podcast fallback when it has not. Waiting for
    // the home feed to answer first — which is what this did — left the old Home
    // on screen for the seconds that request takes, which is the flash the Home
    // grid's "Podcast" tile had. The chip is pinned in the ViewModel, so the feed
    // load that answers afterwards cannot drop it.
    var chipRequested by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(chipTitle, chipParams, state.homeChips) {
        if (chipRequested) return@LaunchedEffect
        val chip = resolveHomeChip(chipTitle, state.homeChips, chipParams) ?: return@LaunchedEffect
        chipRequested = true
        viewModel.openChip(chip)
    }

    FeedScreen(
        onOpenSettings = onOpenSettings,
        onOpenSearch = onOpenSearch,
        onOpenDiscover = onOpenDiscover,
        onOpenGenres = onOpenGenres,
        onOpenFeedPlaylist = onOpenFeedPlaylist,
        onOpenPlaylist = onOpenPlaylist,
        onOpenGenerator = onOpenGenerator,
        onOpenFriends = onOpenFriends,
        onOpenDownloads = onOpenDownloads,
        onOpenFriendProfile = onOpenFriendProfile,
        onOpenNewReleases = onOpenNewReleases,
        onOpenPodcasts = onOpenPodcasts,
        onOpenPodcastShow = onOpenPodcastShow,
        onOpenYouTubeLogin = onOpenYouTubeLogin,
        onOpenRadioFm = onOpenRadioFm,
        onBack = onBack,
        showChipRow = false,
        viewModel = viewModel,
    )
}

/**
 * The chip [FeedChipScreen] has to select: the one YouTube Music lists with the
 * same title (ignoring case and surrounding spaces) when it is there — the
 * podcast chip counts as the same chip under either spelling ("Podcast" /
 * "Podcasts") and under its own params, whatever title the locale gives it —
 * otherwise the [chipParams] the caller passed in the route (the "Mood e
 * generi" table knows the params of every chip it shows), otherwise the guess
 * of [fallbackHomeChip]. Null for chips that cannot be found nor guessed.
 */
internal fun resolveHomeChip(
    chipTitle: String,
    homeChips: List<HomeChip>,
    chipParams: String? = null,
): HomeChip? {
    val title = chipTitle.trim()
    homeChips.firstOrNull { it.title.trim().equals(title, ignoreCase = true) }?.let { return it }
    // The listed podcast chip is the exact object the chip row would hand over,
    // so it has to win over the fallback however the locale spells it.
    if (isPodcastChipTitle(title)) {
        homeChips.firstOrNull { isPodcastChip(it) }?.let { return it }
    }
    chipParams?.trim()?.takeIf { it.isNotEmpty() }?.let { params ->
        return HomeChip(title = title, params = params)
    }
    return fallbackHomeChip(chipTitle)
}

/**
 * The chip YouTube Music serves for the podcast feed, for when the chip row has
 * not listed it (the podcast shelf of the feed falls back to the same chip).
 * Null for chips that cannot be guessed.
 */
internal fun fallbackHomeChip(chipTitle: String): HomeChip? =
    if (isPodcastChipTitle(chipTitle)) podcastHomeChip() else null
