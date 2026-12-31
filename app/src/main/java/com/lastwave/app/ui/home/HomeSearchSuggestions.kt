package com.lastwave.app.ui.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lastwave.app.R
import com.lastwave.app.data.search.SearchResultItem
import com.lastwave.app.ui.common.ArtworkImage

/**
 * The dropdown of the Home search field: what the user sees under the bar while
 * typing, instead of having to finish the word and press the keyboard's search
 * key before anything shows up.
 *
 * One panel over the grid, in the order of usefulness: the query itself as a
 * search action, then the songs the query already finds (each one opens the
 * Search screen on that title) and the YouTube Music completions for the rest
 * of the words. Every row opens the Search screen with that text — the Home
 * never plays anything by itself.
 */
@Composable
internal fun HomeSearchSuggestions(
    state: HomeSearchUiState,
    query: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 3.dp,
        shadowElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
        ) {
            SuggestionRow(
                title = stringResource(R.string.home_search_search_for, query.trim()),
                titleColor = MaterialTheme.colorScheme.primary,
                emphasized = true,
                onClick = { onPick(query) },
                icon = {
                    Icon(
                        imageVector = Icons.Filled.Search,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                },
            )
            state.songs.forEach { song ->
                SearchSuggestionRow(song = song, onClick = { onPick(song.name) })
            }
            state.suggestions.forEach { suggestion ->
                SuggestionRow(
                    title = suggestion,
                    onClick = { onPick(suggestion) },
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.History,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                )
            }
        }
    }
}

/** One of the songs the query already finds: cover, title and artist. */
@Composable
private fun SearchSuggestionRow(
    song: SearchResultItem,
    onClick: () -> Unit,
) {
    SuggestionRow(
        title = song.name,
        subtitle = song.artist,
        onClick = onClick,
        icon = {
            ArtworkImage(
                name = song.name,
                artist = song.artist.orEmpty(),
                embeddedUrl = song.artworkUrl,
                fallbackIcon = Icons.Filled.MusicNote,
                modifier = Modifier.size(40.dp).clip(RoundedCornerShape(8.dp)),
            )
        },
    )
}

@Composable
private fun SuggestionRow(
    title: String,
    onClick: () -> Unit,
    icon: @Composable () -> Unit,
    subtitle: String? = null,
    titleColor: Color = Color.Unspecified,
    emphasized: Boolean = false,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        icon()
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = if (emphasized) FontWeight.SemiBold else FontWeight.Normal,
                color = if (titleColor == Color.Unspecified) MaterialTheme.colorScheme.onSurface else titleColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
