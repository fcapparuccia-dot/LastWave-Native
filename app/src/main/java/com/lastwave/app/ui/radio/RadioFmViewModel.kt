package com.lastwave.app.ui.radio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lastwave.app.data.radio.RadioFavorite
import com.lastwave.app.data.radio.RadioFavoritesRepository
import com.lastwave.app.data.radio.RadioRepository
import com.lastwave.app.data.radio.RadioStation
import com.lastwave.app.data.radio.toPlayableTrack
import com.lastwave.app.playback.MusicPlayer
import com.lastwave.app.playback.PlayableTrack
import com.lastwave.app.playback.RadioStationQueue
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

@HiltViewModel
class RadioFmViewModel @Inject constructor(
    private val radioRepository: RadioRepository,
    private val radioFavorites: RadioFavoritesRepository,
    private val musicPlayer: MusicPlayer,
) : ViewModel() {

    private val _stations = MutableStateFlow<List<RadioStation>>(emptyList())
    val stations: StateFlow<List<RadioStation>> = _stations.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    /** Stazioni col cuore: le stesse che Android Auto elenca in "Radio preferite". */
    val favorites: StateFlow<List<RadioFavorite>> = radioFavorites.favorites

    /** [forceRefresh] ignora la cache del repository e rilegge la directory. */
    fun refresh(forceRefresh: Boolean = false) {
        if (_loading.value) return
        viewModelScope.launch {
            _loading.value = true
            try {
                _stations.value = radioRepository.getItalianStations(forceRefresh = forceRefresh)
            } finally {
                _loading.value = false
            }
        }
    }

    /** Avvia lo stream diretto della stazione (nessuna risoluzione YouTube/InnerTube). */
    fun playStation(station: RadioStation) {
        val track = station.toPlayableTrack()
        viewModelScope.launch { playRadio(track) }
    }

    fun toggleFavorite(station: RadioStation) {
        viewModelScope.launch {
            radioFavorites.toggle(RadioFavorite.fromStation(station))
        }
    }

    /** Avvia lo stream di una stazione preferita: niente directory da rileggere. */
    fun playFavorite(favorite: RadioFavorite) {
        val track = favorite.toPlayableTrack()
        viewModelScope.launch { playRadio(track) }
    }

    /**
     * La coda sono le stazioni preferite, con [track] al suo posto: i tasti
     * skip passano alla preferita successiva invece di restare muti su una
     * coda di un solo elemento.
     */
    private suspend fun playRadio(track: PlayableTrack) {
        val favorites = runCatching { radioFavorites.getAll() }.getOrDefault(emptyList())
        val selection = RadioStationQueue.build(track, favorites)
        musicPlayer.playQueue(selection.tracks, startIndex = selection.startIndex, sourceLabel = "Radio FM")
    }

    /** Toglie la stazione dai preferiti (il cuore rosso della pagina preferiti). */
    fun removeFavorite(favorite: RadioFavorite) {
        viewModelScope.launch {
            radioFavorites.set(favorite, saved = false)
        }
    }
}
