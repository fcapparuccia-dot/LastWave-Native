package com.lastwave.app.ui.radio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.lastwave.app.data.radio.RadioStation

/**
 * L'elenco completo delle stazioni FM, raggiunto dal pulsante "Aggiungi
 * stazione" della pagina preferite: qui si cerca in tutta la directory, si
 * ascolta una stazione e le si mette il cuore, che la fa comparire nella pagina
 * delle preferite. La barra di ricerca è la stessa delle due pagine.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadioStationsScreen(
    onBack: () -> Unit = {},
    viewModel: RadioFmViewModel = hiltViewModel(),
) {
    val stations by viewModel.stations.collectAsState()
    val loading by viewModel.loading.collectAsState()
    val favorites by viewModel.favorites.collectAsState()
    val favoriteIds = remember(favorites) { favorites.mapTo(mutableSetOf()) { it.stationUuid } }
    var query by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.refresh()
    }

    // La directory elenca centinaia di stazioni: senza filtro trovare un
    // network preciso richiede uno scroll lunghissimo. Lo stesso filtro serve
    // alla ricerca Android Auto, che non ha una casella dentro la lista.
    val visibleStations = remember(stations, query) {
        stations.filter { station -> station.matchesSearch(query) }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(text = stringResource(R.string.radio_fm_all_stations)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(R.string.storage_back),
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { viewModel.refresh(forceRefresh = true) },
                        enabled = !loading,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = stringResource(R.string.radio_fm_refresh),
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
            when {
                loading && stations.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator()
                    }
                }

                visibleStations.isEmpty() -> RadioEmptyMessage(
                    message = stringResource(
                        if (stations.isEmpty()) R.string.radio_fm_empty else R.string.radio_fm_no_results,
                    ),
                )

                else -> LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                ) {
                    items(
                        items = visibleStations,
                        key = { it.stationUuid },
                    ) { station ->
                        RadioStationRow(
                            station = station,
                            isFavorite = station.stationUuid in favoriteIds,
                            onClick = { viewModel.playStation(station) },
                            onToggleFavorite = { viewModel.toggleFavorite(station) },
                        )
                    }
                }
            }
        }
    }
}

/** Una stazione della directory: il cuore la aggiunge (o la toglie) dalle preferite. */
@Composable
private fun RadioStationRow(
    station: RadioStation,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (!station.favicon.isNullOrBlank()) {
            AsyncImage(
                model = station.favicon,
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
                text = station.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
            )
            val subtitle = listOf(station.genreDisplay, station.locationDisplay)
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
        IconButton(onClick = onToggleFavorite) {
            Icon(
                imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(
                    if (isFavorite) R.string.radio_fm_favorite_remove else R.string.radio_fm_favorite_add,
                ),
                tint = if (isFavorite) FavoriteHeart else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(
            imageVector = Icons.Filled.PlayArrow,
            contentDescription = null,
        )
    }
}
