package com.lastwave.app.ui.genres

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.lastwave.app.R
import com.lastwave.app.data.music.musicGenres
import com.lastwave.app.ui.common.ExpressiveHeader
import com.lastwave.app.ui.common.GlassHeaderLayout
import com.lastwave.app.ui.common.safeDrawingBottomPadding
import com.lastwave.app.ui.feed.ChipGridTile
import com.lastwave.app.ui.feed.chipGridColor
import com.lastwave.app.ui.player.LocalMiniPlayerScrollClearance

/**
 * The "Generi Musicali" screen of the Home grid: the genre tiles, laid out like
 * the "Generi Mood" table (same two columns, same square-cornered coloured
 * tiles), each one opening the queue of that genre. Tapping a tile only opens
 * the queue — nothing starts playing until the queue page asks for it.
 */
@Composable
fun MusicGenresScreen(
    onBack: () -> Unit = {},
    onOpenGenre: (label: String, tag: String) -> Unit = { _, _ -> },
) {
    GlassHeaderLayout(
        Modifier.fillMaxSize(),
        header = { headerModifier, headerBackdrop ->
            ExpressiveHeader(
                modifier = headerModifier,
                backdrop = headerBackdrop,
                title = stringResource(R.string.home_shortcut_genres),
                onBack = onBack,
            )
        },
    ) { headerInset ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = headerInset,
                bottom = LocalMiniPlayerScrollClearance.current + safeDrawingBottomPadding(),
            ),
            // No gaps, like the "Generi Mood" table: the cells touch each other
            // and the screen edges, so the page reads as a table of tiles.
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalArrangement = Arrangement.spacedBy(0.dp),
        ) {
            itemsIndexed(musicGenres, key = { _, genre -> genre.tag }) { index, genre ->
                ChipGridTile(
                    title = genre.label,
                    color = chipGridColor(index, musicGenres.size),
                    onClick = { onOpenGenre(genre.label, genre.tag) },
                )
            }
        }
    }
}
