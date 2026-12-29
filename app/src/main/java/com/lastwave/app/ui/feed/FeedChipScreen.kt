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

/**
 * The podcast sub-menu of the pre-grid Home: the feed opened straight on one
 * YouTube Music condition chip ([chipTitle], the "Podcast" one for the Home
 * grid's "Podcast" tile), with the chip row itself hidden so only that chip's
 * content is shown — the same shelves and podcast hero tapping the chip used
 * to show, without the All/Podcast/Attività fisica row.
 *
 * [chipTitle] is selected as soon as the feed has answered (see [resolveHomeChip];
 * [chipParams] is the chip's own params, passed by the "Mood e generi" table so
 * the chip is still found when the row no longer lists that title), and the
 * back arrow (or the back gesture, since [FeedScreen] is hosted with `onBack`)
 * returns to the previous screen instead of only dropping the chip.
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
    // The chip row only exists once YouTube Music answered the home request, so
    // the selection has to wait for it. It is applied once and never again:
    // otherwise tapping "All" (or any other chip) would be undone immediately.
    var chipApplied by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(chipTitle, chipParams, state.homeChips, state.isLoading, state.isFeedUpdating) {
        if (chipApplied || state.isLoading || state.isFeedUpdating) return@LaunchedEffect
        val chip = resolveHomeChip(chipTitle, state.homeChips, chipParams) ?: return@LaunchedEffect
        chipApplied = true
        viewModel.onHomeChipSelected(chip)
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
 * same title (ignoring case and surrounding spaces) when it is there, otherwise
 * the [chipParams] the caller passed in the route (the "Mood e generi" table
 * knows the params of every chip it shows), otherwise the guess of
 * [fallbackHomeChip]. Null for chips that cannot be found nor guessed.
 */
internal fun resolveHomeChip(
    chipTitle: String,
    homeChips: List<HomeChip>,
    chipParams: String? = null,
): HomeChip? {
    val title = chipTitle.trim()
    homeChips.firstOrNull { it.title.trim().equals(title, ignoreCase = true) }?.let { return it }
    chipParams?.trim()?.takeIf { it.isNotEmpty() }?.let { params ->
        return HomeChip(title = title, params = params)
    }
    return fallbackHomeChip(chipTitle)
}

/**
 * The chip YouTube Music serves for the podcast feed, for when the chip row
 * has not listed it (the podcast shelf header of the old feed falls back to
 * the same params). Null for chips that cannot be guessed.
 */
internal fun fallbackHomeChip(chipTitle: String): HomeChip? = when {
    chipTitle.trim().equals("Podcasts", ignoreCase = true) ->
        HomeChip(title = "Podcasts", params = "ggMPOg1mZWVkX3BvZGNhc3Rz")
    else -> null
}
