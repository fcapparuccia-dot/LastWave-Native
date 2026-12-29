package com.lastwave.app.ui.home

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.NewReleases
import androidx.compose.material.icons.filled.Podcasts
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lastwave.app.R

/** Shortest a shortcut tile may get; below it the Home lets the grid scroll instead. */
internal val HomeShortcutTileMinHeight = 96.dp

/** Gap between rows and between tiles, 16 dp on both axes. */
internal val HomeShortcutGap = 16.dp

/**
 * Rows the grid draws: three 3-tile rows plus the full-width "Moods & genres"
 * row. Keep in sync with [rememberHomeShortcuts], which is what actually
 * decides how many rows `chunked(3)` produces.
 */
internal const val HomeShortcutRows = 4

/** Four rows of [HomeShortcutTileMinHeight] plus three 16 dp gaps. */
internal val HomeShortcutGridMinHeight =
    HomeShortcutTileMinHeight * HomeShortcutRows + HomeShortcutGap * (HomeShortcutRows - 1)

/**
 * Quick access tile of the Home tab. The ten colours are fixed on purpose and
 * do not come from the Material scheme: every tile keeps its own hue under all
 * themes (Settings > Appearance), like the shortcut tiles of the old feed.
 */
internal data class HomeShortcut(
    @StringRes val label: Int,
    val icon: ImageVector,
    val container: Color,
    val content: Color,
)


/**
 * The grid in tap order: Libreria, Radio FM, Podcast, Creato per te, Di
 * tendenza, Nuove uscite, Ascoltati di recente, Infinity, Generi Musicali, and
 * the tenth "Moods & genres" tile, which ends up alone on the fourth row.
 */
@Composable
internal fun rememberHomeShortcuts(): List<HomeShortcut> {
    // On the light theme lime and gold turn into darker tints with white
    // content, the same way the light LastWave palette handles primary.
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    return remember(light) {
        listOf(
            HomeShortcut(
                label = R.string.nav_playlists,
                icon = Icons.Filled.LibraryMusic,
                container = if (light) Color(0xFF486300) else Color(0xFFC9FB00),
                content = if (light) Color(0xFFFFFFFF) else Color(0xFF1A2D00),
            ),
            HomeShortcut(
                label = R.string.radio_fm_title,
                icon = Icons.Filled.Radio,
                container = Color(0xFF0A7285),
                content = Color(0xFFE8FBFF),
            ),
            HomeShortcut(
                label = R.string.podcasts_title,
                icon = Icons.Filled.Podcasts,
                container = Color(0xFF6A3FD0),
                content = Color(0xFFF4F0FF),
            ),
            HomeShortcut(
                label = R.string.home_shortcut_for_you,
                icon = Icons.Filled.AutoAwesome,
                container = Color(0xFFC2326F),
                content = Color(0xFFFFF0F6),
            ),
            HomeShortcut(
                label = R.string.feed_trending,
                icon = Icons.Filled.TrendingUp,
                container = Color(0xFFB54E0D),
                content = Color(0xFFFFF3E8),
            ),
            HomeShortcut(
                label = R.string.feed_releases,
                icon = Icons.Filled.NewReleases,
                container = Color(0xFF22794A),
                content = Color(0xFFEAFBF0),
            ),
            HomeShortcut(
                label = R.string.wave_widget_recently_played,
                icon = Icons.Filled.History,
                container = Color(0xFF1F5FC0),
                content = Color(0xFFECF4FF),
            ),
            HomeShortcut(
                label = R.string.home_shortcut_infinity,
                icon = Icons.Filled.AllInclusive,
                container = if (light) Color(0xFF8A6B00) else Color(0xFFC9960A),
                content = if (light) Color(0xFFFFFFFF) else Color(0xFF241B00),
            ),
            HomeShortcut(
                label = R.string.home_shortcut_genres,
                icon = Icons.Filled.Category,
                container = Color(0xFFB32B21),
                content = Color(0xFFFFF0EE),
            ),
            // Tenth tile. It is alone on its row, so the grid stretches it over
            // the whole width (see `wide` in HomeShortcutTile). Icon and label
            // are the ones of the screen it opens (the moods table of
            // MoodChipsScreen, which titles itself with the same string), so
            // tile and page title read the same in every language.
            HomeShortcut(
                label = R.string.moods_title,
                icon = Icons.Filled.Mood,
                container = Color(0xFF3D47A8),
                content = Color(0xFFEDEFFF),
            ),
        )
    }
}

/**
 * One shortcut: 24 → 32 dp icon top-left, label bottom-left, 18 dp corners,
 * 12 dp inner padding, a 2 dp shadow and a 1 dp rim that runs from white at the
 * top (the light) to black at the bottom. The tile has no fixed height: it
 * grows to fill its row and icon and label follow (never past 32 dp / 17 sp),
 * so the same composable works both in the elastic grid and in the scrolling
 * fallback.
 *
 * [wide] is for the tile that ends up alone on its row ("Moods & genres"): it
 * keeps the same surface, rim and padding, but lays icon and label out as a
 * banner — icon at the left (aligned with the icons of the rows above), label
 * beside it, both vertically centred — instead of a Column over a lot of empty
 * width.
 */
@Composable
internal fun HomeShortcutTile(
    shortcut: HomeShortcut,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    wide: Boolean = false,
) {
    val shape = RoundedCornerShape(18.dp)
    BoxWithConstraints(
        modifier = modifier
            .heightIn(min = HomeShortcutTileMinHeight)
            .shadow(2.dp, shape, clip = false)
            .clip(shape)
            .background(shortcut.container)
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.16f), Color.Black.copy(alpha = 0.10f)),
                ),
                shape = shape,
            )
            .clickable(onClick = onClick),
    ) {
        val tilePadding = 12.dp
        val grow = (maxHeight / HomeShortcutTileMinHeight).coerceIn(1f, 1.6f)
        // The label grows with the height (13 sp at 96 dp, 17 sp at 126 dp) but
        // stops before wrapping onto a third line: 0.21 of the content width is
        // what "Di tendenza" / "Ascoltati di recente" need at 17 sp.
        val byHeight = 13f * grow
        val byWidth = with(LocalDensity.current) {
            ((maxWidth - tilePadding * 2) * 0.21f).toSp().value
        }
        val labelSize = minOf(byHeight, byWidth).coerceIn(11.5f, 17f)
        val iconSize = (24f * grow).coerceAtMost(32f).dp
        val labelStyle = MaterialTheme.typography.labelMedium.copy(
            fontSize = labelSize.sp,
            lineHeight = (labelSize * 1.25f).sp,
        )
        if (wide) {
            Row(
                modifier = Modifier.fillMaxSize().padding(tilePadding),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Icon(
                    imageVector = shortcut.icon,
                    contentDescription = null, // the label beside it already describes the tile
                    tint = shortcut.content,
                    modifier = Modifier.size(iconSize),
                )
                Text(
                    text = stringResource(shortcut.label),
                    style = labelStyle,
                    color = shortcut.content,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(tilePadding),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Icon(
                    imageVector = shortcut.icon,
                    contentDescription = null, // the label below already describes the tile
                    tint = shortcut.content,
                    modifier = Modifier.size(iconSize),
                )
                Text(
                    text = stringResource(shortcut.label),
                    style = labelStyle,
                    color = shortcut.content,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * The grid, 16 dp between tiles; [onShortcutClick] receives the index 0..9 in
 * [rememberHomeShortcuts] order. Rows are `chunked(3)`, so the tenth tile lands
 * alone on the last row and takes the whole width (`wide`), as a banner under
 * the 3 × 3 block.
 *
 * With [fillHeight] the rows are `weight(1f)` and the grid takes the height it
 * is given (it has to be measured by a bounded parent, as `Modifier.weight(1f)`
 * does in HomeTabScreen); without it every row is [HomeShortcutTileMinHeight]
 * tall, which is what the scrolling fallback needs (weights cannot be measured
 * against an infinite height).
 *
 * The grid is built by hand (`chunked(3)` + `Row`s) instead of a
 * `LazyVerticalGrid` so it can live inside the Home column, and the 16 dp gaps
 * are deliberate: rows and columns are weighted, so widening the gap shrinks
 * the tiles and lightens the grid.
 */
@Composable
internal fun HomeShortcutGrid(
    onShortcutClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    fillHeight: Boolean = true,
    shortcuts: List<HomeShortcut> = rememberHomeShortcuts(),
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(HomeShortcutGap)) {
        shortcuts.chunked(3).forEachIndexed { rowIndex, rowItems ->
            Row(
                modifier = Modifier
                    .then(if (fillHeight) Modifier.weight(1f) else Modifier.height(HomeShortcutTileMinHeight))
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(HomeShortcutGap),
            ) {
                rowItems.forEachIndexed { columnIndex, shortcut ->
                    HomeShortcutTile(
                        shortcut = shortcut,
                        onClick = { onShortcutClick(rowIndex * 3 + columnIndex) },
                        // A row with a single tile is the last one: the tile
                        // spans the full width instead of a third of it.
                        wide = rowItems.size == 1,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                    )
                }
            }
        }
    }
}
