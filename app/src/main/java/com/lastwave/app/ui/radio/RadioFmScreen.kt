package com.lastwave.app.ui.radio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.lastwave.app.R
import com.lastwave.app.data.radio.RadioFavorite

/**
 * La pagina "Radio FM" del riquadro della Home: solo le stazioni col cuore,
 * con il cuore rosso per toglierle e il pulsante "Aggiungi stazione" che apre
 * l'elenco completo ([RadioStationsScreen]). La barra di ricerca resta in
 * entrambe le pagine: qui filtra le preferite, là tutta la directory.
 *
 * Le preferite arrivano da [com.lastwave.app.data.radio.RadioFavoritesRepository]:
 * sono le stesse stazioni che Android Auto elenca e che il cuore del player
 * salva, e ognuna porta con sé stream e MIME, quindi si riascoltano senza
 * rileggere la directory.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadioFmScreen(
    onBack: () -> Unit = {},
    onAddStation: () -> Unit = {},
    viewModel: RadioFmViewModel = hiltViewModel(),
) {
    val favorites by viewModel.favorites.collectAsState()
    var query by rememberSaveable { mutableStateOf("") }

    val visibleFavorites = remember(favorites, query) {
        favorites.filter { favorite -> favorite.matchesSearch(query) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.radio_fm_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.storage_back),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
        ) {
            RadioSearchField(query = query, onQueryChange = { query = it })
            FilledTonalButton(
                onClick = onAddStation,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 4.dp),
                shape = CircleShape,
            ) {
                Icon(imageVector = Icons.Filled.Add, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.radio_fm_add_station))
            }
            when {
                favorites.isEmpty() -> RadioEmptyMessage(
                    message = stringResource(R.string.radio_fm_favorites_empty),
                    hint = stringResource(R.string.radio_fm_favorites_empty_hint),
                )

                visibleFavorites.isEmpty() -> RadioEmptyMessage(
                    message = stringResource(R.string.radio_fm_no_results),
                )

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    items(
                        items = visibleFavorites,
                        key = { it.stationUuid },
                    ) { favorite ->
                        RadioFavoriteRow(
                            favorite = favorite,
                            onClick = { viewModel.playFavorite(favorite) },
                            onRemove = { viewModel.removeFavorite(favorite) },
                        )
                    }
                }
            }
        }
    }
}

/** Una stazione preferita: si tocca per ascoltarla, il cuore rosso la toglie. */
@Composable
private fun RadioFavoriteRow(
    favorite: RadioFavorite,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!favorite.favicon.isNullOrBlank()) {
            AsyncImage(
                model = favorite.favicon,
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape),
            )
        } else {
            Icon(
                imageVector = Icons.Filled.Audiotrack,
                contentDescription = null,
                modifier = Modifier.size(40.dp),
            )
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = favorite.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
            val subtitle = listOf(favorite.genre, favorite.locationDisplay)
                .filter { it.isNotBlank() }
                .joinToString(" \u2022 ")
            if (subtitle.isNotBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = Modifier.width(4.dp))
        IconButton(onClick = onRemove) {
            Icon(
                imageVector = Icons.Filled.Favorite,
                contentDescription = stringResource(R.string.radio_fm_favorite_remove),
                tint = FavoriteHeart,
            )
        }
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
        )
    }
}
