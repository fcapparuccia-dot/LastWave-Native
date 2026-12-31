package com.lastwave.app.ui.feed

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lastwave.app.R
import com.lastwave.app.data.music.HomeChip
import com.lastwave.app.data.music.isPodcastChip
import com.lastwave.app.ui.common.ExpressiveHeader
import com.lastwave.app.ui.common.GlassHeaderLayout
import com.lastwave.app.ui.common.safeDrawingBottomPadding
import com.lastwave.app.ui.moods.MoodsLoadMessage
import com.lastwave.app.ui.player.LocalMiniPlayerScrollClearance

/** Width / height of one cell of the table. */
private const val CHIP_TILE_ASPECT_RATIO = 1.45f

/** Hue the table starts at; the rest of the wheel is split evenly from here. */
private const val CHIP_TILE_HUE_START = 16f

/** Strong enough to tell one hue from the next. */
private const val CHIP_TILE_SATURATION = 0.68f

/** The two tones the grid alternates: light for the ink label, deep for white. */
private const val CHIP_TILE_LIGHT_VALUE = 0.72f
private const val CHIP_TILE_DEEP_VALUE = 0.42f

/** Label colour of the light tiles. */
private val CHIP_TILE_INK = Color(0xFF12161C)

/** Contrast the label has to reach on its tile. */
internal const val CHIP_TILE_MIN_CONTRAST = 4.5f

/**
 * The mood/activity chips of the pre-grid Home — the entries of its chip row,
 * minus "All" (drawn by the row itself, not a chip) and Podcast (it has the
 * tile and the sub-menu of its own) — as a table of tiles, one colour each.
 *
 * The Home grid opens it from the "Generi Mood" tile, and [onOpenChip] gets
 * the tapped chip so it can be opened exactly like tapping it in the old row
 * did.
 */
@Composable
fun MoodChipsScreen(
    onBack: () -> Unit,
    onOpenChip: (HomeChip) -> Unit,
    viewModel: FeedViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val chips = remember(state.homeChips) { moodChips(state.homeChips) }
    val loadingDescription = stringResource(R.string.moods_loading)
    GlassHeaderLayout(
        Modifier.fillMaxSize(),
        header = { headerModifier, headerBackdrop ->
            ExpressiveHeader(
                modifier = headerModifier,
                backdrop = headerBackdrop,
                title = stringResource(R.string.moods_title),
                onBack = onBack,
            )
        },
    ) { headerInset ->
        when {
            chips.isNotEmpty() -> LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = headerInset,
                    bottom = LocalMiniPlayerScrollClearance.current + safeDrawingBottomPadding(),
                ),
                // No gaps: the cells touch each other and the screen edges, so
                // the page reads as a table and not as the Home grid of cards.
                horizontalArrangement = Arrangement.spacedBy(0.dp),
                verticalArrangement = Arrangement.spacedBy(0.dp),
            ) {
                itemsIndexed(chips, key = { index, chip -> "$index:${chip.title}" }) { index, chip ->
                    ChipGridTile(
                        title = chip.title,
                        color = chipGridColor(index, chips.size),
                        onClick = { onOpenChip(chip) },
                    )
                }
            }
            state.isLoading || state.isFeedUpdating -> Box(
                Modifier.fillMaxSize().padding(top = headerInset),
                contentAlignment = Alignment.Center,
            ) {
                CircularProgressIndicator(Modifier.semantics { contentDescription = loadingDescription })
            }
            else -> Box(Modifier.fillMaxSize().padding(top = headerInset)) {
                MoodsLoadMessage(failed = state.error != null, onRetry = viewModel::refresh)
            }
        }
    }
}

/**
 * One cell of the table: a square-cornered block of its own colour with the
 * chip title centred in bold. Deliberately unlike a Home shortcut tile (which
 * is rounded, shadowed, spaced out and carries an icon): no corners, no shadow,
 * no rim, no icon, and its own colour instead of the Material scheme's.
 *
 * Shared with the "Generi Musicali" screen, whose genre tiles are the same kind
 * of cell (see `MusicGenresScreen`).
 */
@Composable
internal fun ChipGridTile(
    title: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .aspectRatio(CHIP_TILE_ASPECT_RATIO)
            .background(color)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = chipGridContent(color),
            textAlign = TextAlign.Center,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

/**
 * The title the table leaves out besides the podcast chip: "All" is the row's
 * own button, not a chip. Podcast has the tile of its own (the tile opens the
 * podcast sub-menu instead), so [isPodcastChip] drops it under either spelling
 * YouTube Music uses and whatever params it carries.
 */
private const val ALL_CHIP_TITLE = "All"

/**
 * The chips the table shows, in the order YouTube Music lists them: blanks and
 * duplicates dropped, "All" and Podcast dropped (matched ignoring case and
 * surrounding spaces, like the rest of the chip code does).
 */
internal fun moodChips(chips: List<HomeChip>): List<HomeChip> = chips
    .filter { chip ->
        val title = chip.title.trim()
        title.isNotEmpty() &&
            !title.equals(ALL_CHIP_TITLE, ignoreCase = true) &&
            !isPodcastChip(chip)
    }
    .distinctBy { it.title.trim().lowercase() }

/**
 * Colour of the tile at [index] out of [count]: the hue wheel is split evenly,
 * so no two tiles of the same table share a colour, and the tone alternates
 * between light and deep, so neighbours differ in brightness too. Fixed colours,
 * not Material roles, so the table keeps them under every theme (as the Home
 * tiles do).
 *
 * A light tone that happens to land on a mid grey (too close to both inks to be
 * readable) is deepened to the deep tone instead: [chipGridContent] then gives
 * it the white label, and [CHIP_TILE_MIN_CONTRAST] holds everywhere.
 */
internal fun chipGridColor(index: Int, count: Int): Color {
    val slots = count.coerceAtLeast(1)
    val hue = (CHIP_TILE_HUE_START + index * (360f / slots)) % 360f
    val value = if (index % 2 == 0) CHIP_TILE_LIGHT_VALUE else CHIP_TILE_DEEP_VALUE
    val tile = Color.hsv(hue, CHIP_TILE_SATURATION, value)
    if (tileLabelContrast(tile) >= CHIP_TILE_MIN_CONTRAST) return tile
    return Color.hsv(hue, CHIP_TILE_SATURATION, value * 0.62f)
}

/** White on the deep tiles, dark ink on the light ones — whichever reads better. */
internal fun chipGridContent(color: Color): Color =
    if (contrastRatio(Color.White, color) >= contrastRatio(CHIP_TILE_INK, color)) {
        Color.White
    } else {
        CHIP_TILE_INK
    }

/** WCAG contrast ratio of the two colours (1 = none, 21 = black on white). */
internal fun contrastRatio(first: Color, second: Color): Float {
    val a = first.luminance()
    val b = second.luminance()
    return (maxOf(a, b) + 0.05f) / (minOf(a, b) + 0.05f)
}

/** Contrast of the label [chipGridContent] would put on [tile]. */
private fun tileLabelContrast(tile: Color): Float = contrastRatio(chipGridContent(tile), tile)

