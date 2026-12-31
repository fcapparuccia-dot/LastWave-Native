package com.lastwave.app.ui.home

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.R
import com.lastwave.app.data.feed.FeedData
import com.lastwave.app.ui.common.ArtworkImage
import com.lastwave.app.ui.common.LocalAmbientAnimationsActive
import com.lastwave.app.ui.common.headerGlassWash
import com.lastwave.app.ui.feed.FeedUiState
import com.lastwave.app.ui.feed.FeedViewModel
import com.lastwave.app.ui.queue.QueueSources
import com.lastwave.app.ui.shell.FloatingNavDefaults
import com.lastwave.app.ui.theme.LayerBackdrop
import com.lastwave.app.ui.theme.LocalLiquidGlass
import com.lastwave.app.ui.theme.headerLiquidGlass
import com.lastwave.app.ui.theme.isLiquidGlassBackdropSupported
import com.lastwave.app.ui.theme.liquidGlassSource
import com.lastwave.app.ui.theme.rememberLayerBackdrop
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * The Home tab of the bottom bar (MainTab.FEED), replacing the old feed on this
 * tab: a fixed layout with no scrolling list — top bar (account button +
 * search field), greeting with today's date and the shortcut grid (three rows
 * of three tiles plus the "Generi Mood" tile in the first slot of the fourth
 * one, with the two slots beside it left open). There is no player bar of its
 * own: the dock's mini player (PlayerHost) already sits above the bottom bar,
 * so a second one here would only duplicate it and eat the height the fourth
 * row needs. Design notes and rationale live in `lastwave-home-draft/`
 * (pieces 1–6).
 *
 * Every control is wired to something that already exists:
 *
 *  - account button → Settings; search field → Search, with the live
 *    suggestions shown right under the bar while typing (the keyboard's
 *    search key and the mic hand the text over as the query);
 *  - Libreria → Playlists tab; Radio FM → the favorites page of the radio (the
 *    full station list is its "Aggiungi stazione" button); Nuove uscite →
 *    the new releases page, split into singles and albums; Ascoltati di
 *    recente → the recently played page;
 *  - Generi Mood → the old chip row's entries (minus All and Podcast) as a
 *    table of differently coloured tiles, each one opening its chip;
 *  - Generi Musicali → the twelve genre tiles, each one opening the queue of
 *    its genre;
 *  - Podcast → the old Home feed opened on the Podcasts chip, chip row hidden:
 *    the podcast sub-menu the chip used to open;
 *  - Creato per te, Di tendenza, Infinity → their queue page: the whole list
 *    of tracks of that section with the "Riproduzione casuale" button.
 *    Tapping the tile never starts music by itself.
 *
 * If the screen is too short for the grid (four 96 dp rows plus the greeting)
 * the grid becomes vertically scrollable instead of squeezing the tiles
 * further, so nothing is ever clipped or overlapped by the floating dock: the
 * content reserves [FloatingNavDefaults.contentBottomPadding], which already
 * accounts for the dock, the nav-bar inset and the mini player that sits above
 * the dock.
 */
@Composable
fun HomeTabScreen(
    onOpenSettings: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSearchQuery: (String) -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenRadioFm: () -> Unit,
    onOpenPodcasts: () -> Unit,
    onOpenNewReleases: () -> Unit,
    onOpenMusicGenres: () -> Unit,
    onOpenMoods: () -> Unit,
    onOpenFeedPlaylist: (String) -> Unit,
    onOpenQueue: (source: String, arg: String, title: String) -> Unit = { _, _, _ -> },
    modifier: Modifier = Modifier,
    viewModel: FeedViewModel = hiltViewModel(),
    searchViewModel: HomeSearchViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchState by searchViewModel.uiState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var searchFocused by remember { mutableStateOf(false) }
    // Labels the queue pages are titled with: the tile's own label, so the page
    // the tile opens reads the same in every language.
    val madeForYouLabel = stringResource(R.string.home_shortcut_for_you)
    val trendingLabel = stringResource(R.string.feed_trending)
    val infinityLabel = stringResource(R.string.home_shortcut_infinity)
    // Every way out of the field (keyboard search key, a suggestion, the voice
    // result) leaves it empty, so coming back to the Home never shows the old
    // query with its suggestions still open.
    val submitSearch: (String) -> Unit = { text ->
        if (text.isBlank()) onOpenSearch() else onOpenSearchQuery(text.trim())
        searchViewModel.clear()
        searchFocused = false
        query = ""
    }

    val background = MaterialTheme.colorScheme.background
    var topBarHeightPx by remember { mutableIntStateOf(0) }
    // The content layer is the glass backdrop source, so the header refracts
    // what actually sits behind it; the header also bakes in its own wash so it
    // keeps a tint even over a flat background.
    // rememberUpdatedState: the backdrop is remembered once, so it must read the
    // theme colours and the bar height of the latest composition instead of the
    // ones captured on the first draw.
    val wash = rememberUpdatedState(headerGlassWash())
    val backdropColor = rememberUpdatedState(background)
    val backdrop = rememberLayerBackdrop {
        drawRect(backdropColor.value)
        drawRect(wash.value, size = Size(size.width, topBarHeightPx.toFloat()))
        drawContent()
    }
    val glass = LocalLiquidGlass.current && isLiquidGlassBackdropSupported() && backdrop != null
    val barBackdrop = backdrop.takeIf { glass }
    val topBarHeight = with(LocalDensity.current) { topBarHeightPx.toDp() }
    val bottomClearance = FloatingNavDefaults.contentBottomPadding()

    val onShortcutClick: (Int) -> Unit = { index ->
        when (index) {
            0 -> onOpenLibrary()
            1 -> onOpenRadioFm()
            2 -> onOpenPodcasts()
            3 -> {
                // "Creato per te" no longer starts playback: it opens the queue
                // page of the user's My Mix, where every track is listed and the
                // "Riproduzione casuale" button starts the shuffled queue.
                val myMix = uiState.activeFeed().quickTiles.firstOrNull {
                    it.collection == "my_mix" || it.title.equals("My Mix", ignoreCase = true)
                }
                onOpenQueue(
                    QueueSources.MY_MIX,
                    myMix?.playlistId.orEmpty(),
                    myMix?.title?.takeIf { it.isNotBlank() } ?: madeForYouLabel,
                )
            }
            4 -> {
                // "Di tendenza": the charts queue, listed on its own page instead
                // of playing from the top straight away.
                onOpenQueue(QueueSources.CHARTS, "", trendingLabel)
            }
            5 -> onOpenNewReleases()
            6 -> onOpenFeedPlaylist("yt_recent")
            7 -> {
                // "Infinity": the infinite radio pool on its queue page, not a
                // random track started by the tap.
                onOpenQueue(QueueSources.INFINITY, "", infinityLabel)
            }
            8 -> onOpenMusicGenres()
            9 -> onOpenMoods()
        }
    }

    Box(modifier.fillMaxSize().background(background)) {
        Box(
            Modifier
                .fillMaxSize()
                .liquidGlassSource(if (glass) backdrop else null),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = topBarHeight)
                    .padding(horizontal = 16.dp)
                    .padding(bottom = bottomClearance + 16.dp),
            ) {
                HomeGreeting(modifier = Modifier.padding(top = 24.dp))
                BoxWithConstraints(
                    modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 20.dp),
                ) {
                    if (maxHeight >= HomeShortcutGridMinHeight) {
                        HomeShortcutGrid(
                            onShortcutClick = onShortcutClick,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        // Too short for four 96 dp rows: scroll the grid instead
                        // of squeezing the tiles below their minimum.
                        Column(
                            modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
                        ) {
                            HomeShortcutGrid(
                                onShortcutClick = onShortcutClick,
                                fillHeight = false,
                            )
                        }
                    }
                }
            }
        }

        HomeTopBar(
            query = query,
            onQueryChange = { text ->
                query = text
                searchViewModel.onQueryChange(text)
            },
            onSearch = { submitSearch(query) },
            onFocusChanged = { searchFocused = it },
            onVoiceResult = { spoken -> submitSearch(spoken) },
            onOpenSettings = onOpenSettings,
            avatarUrl = uiState.avatarUrl,
            backdrop = barBackdrop,
            modifier = Modifier
                .align(Alignment.TopCenter)
                // Before the paddings on purpose: the height the content has to
                // clear is the whole bar, status bar inset and 10 dp included.
                .onSizeChanged { if (it.height != topBarHeightPx) topBarHeightPx = it.height }
                .statusBarsPadding()
                .padding(start = 16.dp, end = 16.dp, top = 10.dp),
        )

        // The live suggestions of the field, drawn over the grid right under
        // the bar while the user types (see HomeSearchSuggestions): no more
        // waiting for the whole word and the keyboard's search key to see them.
        if (searchFocused && query.isNotBlank()) {
            HomeSearchSuggestions(
                state = searchState,
                query = query,
                onPick = { text -> submitSearch(text) },
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = topBarHeight + 6.dp)
                    .padding(horizontal = 16.dp)
                    .widthIn(max = 620.dp),
            )
        }
    }
}

/** Same feed the old feed screen worked on: the fresh one while it is still
 *  updating, otherwise the last complete one, so the tiles do not empty out
 *  mid-refresh. */
private fun FeedUiState.activeFeed(): FeedData =
    if (isFeedUpdating) feedData else lastCompletedFeed ?: feedData

/**
 * "Buonasera" + "Martedì 29 Dicembre": headline and a secondary line under it.
 * The tab stays composed while other tabs are shown, so both strings are
 * re-read whenever the page becomes visible again (LocalAmbientAnimationsActive
 * is false off-screen) — otherwise a Home left open overnight would keep
 * yesterday's date and the old greeting.
 */
@Composable
private fun HomeGreeting(modifier: Modifier = Modifier) {
    val visible = LocalAmbientAnimationsActive.current
    val hour = remember(visible) { LocalTime.now().hour }
    val today = remember(visible) { todayLabel() }
    Column(modifier = modifier) {
        Text(
            text = stringResource(greetingRes(hour)),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = today,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** 05–12 Buongiorno, 13–21 Buonasera, 22–04 Buonanotte. The strings already
 *  exist for the old feed header. */
@StringRes
internal fun greetingRes(hour: Int): Int = when (hour) {
    in 5..12 -> R.string.feed_greeting_morning
    in 13..21 -> R.string.feed_greeting_evening
    else -> R.string.feed_greeting_night
}

/** "Martedì 29 Dicembre": weekday and month with their initial capital. */
internal fun todayLabel(
    date: LocalDate = LocalDate.now(),
    locale: Locale = Locale.getDefault(),
): String {
    val formatter = DateTimeFormatter.ofPattern("EEEE d MMMM", locale)
    return date.format(formatter)
        .split(" ")
        .joinToString(" ") { word ->
            if (word.isEmpty()) word else word.replaceFirstChar { it.titlecase(locale) }
        }
}

/**
 * Top bar: the account button (48 dp, opens Settings) and the search field
 * filling the rest of the row. Both are header glass — [headerLiquidGlass]
 * draws them, and when glass is not available they fall back to
 * `surfaceContainerHighest` so they stay readable and tappable.
 */
@Composable
private fun HomeTopBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onVoiceResult: (String) -> Unit,
    onOpenSettings: () -> Unit,
    avatarUrl: String?,
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val settingsLabel = stringResource(R.string.settings)
        val hasAvatar = !avatarUrl.isNullOrBlank()
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .then(
                    if (backdrop != null) {
                        Modifier.headerLiquidGlass(backdrop, CircleShape)
                    } else {
                        Modifier.background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    },
                ),
            contentAlignment = Alignment.Center,
        ) {
            IconButton(
                onClick = onOpenSettings,
                // The avatar has no content description of its own, so the
                // button carries the label in that case.
                modifier = Modifier
                    .size(48.dp)
                    .then(
                        if (hasAvatar) {
                            Modifier.semantics { contentDescription = settingsLabel }
                        } else {
                            Modifier
                        },
                    ),
            ) {
                if (hasAvatar) {
                    // Same name/artist pair as ProfileAvatar, so the artwork
                    // slot and its cached image are shared with the profile
                    // header instead of being resolved twice.
                    ArtworkImage(
                        name = "profile",
                        artist = "avatar",
                        embeddedUrl = avatarUrl,
                        fallbackIcon = Icons.Filled.AccountCircle,
                        modifier = Modifier.size(32.dp).clip(CircleShape),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Filled.AccountCircle,
                        contentDescription = settingsLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(26.dp),
                    )
                }
            }
        }
        Spacer(Modifier.width(10.dp))
        HomeSearchField(
            query = query,
            onQueryChange = onQueryChange,
            onSearch = onSearch,
            onFocusChanged = onFocusChanged,
            onVoiceResult = onVoiceResult,
            backdrop = backdrop,
            modifier = Modifier.weight(1f),
        )
    }
}

/**
 * Search field of the top bar: 56 dp tall pill, leading magnifier that turns
 * primary once the field is in use (focused or with text), the hint that
 * disappears as soon as something is typed, a clear button while there is text
 * and the mic. Focus raises the surface and draws a primary border in both the
 * glass and the flat variant, so the field always shows where it has focus.
 *
 * Enter/IME search with text calls [onSearch] (which opens Search with the
 * query); empty it just opens Search. The mic is the same system
 * RecognizerIntent Search already uses and hands the recognised words back
 * through [onVoiceResult].
 */
@Composable
private fun HomeSearchField(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearch: () -> Unit,
    onFocusChanged: (Boolean) -> Unit,
    onVoiceResult: (String) -> Unit,
    backdrop: LayerBackdrop?,
    modifier: Modifier = Modifier,
) {
    val colors = MaterialTheme.colorScheme
    val context = LocalContext.current
    var focused by remember { mutableStateOf(false) }
    val active = focused || query.isNotEmpty()
    val voiceLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val spoken = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!spoken.isNullOrBlank()) onVoiceResult(spoken)
        }
    }

    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = colors.onSurface),
        cursorBrush = SolidColor(colors.primary),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { onSearch() }),
        modifier = modifier
            .fillMaxWidth()
            .height(56.dp)
            .onFocusChanged {
                focused = it.isFocused
                onFocusChanged(it.isFocused)
            },
        decorationBox = { innerTextField ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .then(
                        if (backdrop != null) {
                            Modifier.headerLiquidGlass(backdrop, CircleShape)
                        } else {
                            Modifier.background(
                                if (focused) colors.surfaceContainerHigh else colors.surfaceContainerHighest,
                            )
                        },
                    )
                    .then(
                        if (focused) {
                            Modifier.border(1.dp, colors.primary.copy(alpha = 0.55f), CircleShape)
                        } else {
                            Modifier
                        },
                    )
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Filled.Search,
                    contentDescription = stringResource(R.string.search_cd),
                    tint = if (active) colors.primary else colors.onSurfaceVariant.copy(alpha = 0.75f),
                    modifier = Modifier.size(20.dp),
                )
                Spacer(Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(R.string.home_search_hint),
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant.copy(alpha = 0.74f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    innerTextField()
                }
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Filled.Clear,
                            contentDescription = stringResource(R.string.search_clear_cd),
                            tint = colors.onSurfaceVariant,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                IconButton(
                    onClick = {
                        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                            putExtra(
                                RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                                RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                            )
                            putExtra(
                                RecognizerIntent.EXTRA_PROMPT,
                                context.getString(R.string.search_voice_prompt),
                            )
                            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
                        }
                        try {
                            voiceLauncher.launch(intent)
                        } catch (_: ActivityNotFoundException) {
                            Toast.makeText(
                                context,
                                R.string.search_voice_unavailable,
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = stringResource(R.string.search_voice_cd),
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        },
    )
}


