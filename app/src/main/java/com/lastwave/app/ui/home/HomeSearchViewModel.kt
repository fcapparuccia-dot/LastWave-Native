package com.lastwave.app.ui.home

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.lastwave.app.data.search.SearchRepository
import com.lastwave.app.data.search.SearchResultItem
import com.lastwave.app.data.search.SearchTab
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class HomeSearchUiState(
    val query: String = "",
    val suggestions: List<String> = emptyList(),
    val songs: List<SearchResultItem> = emptyList(),
)

/**
 * The live suggestions of the Home search field: what the user sees while
 * typing, before pressing the keyboard's search key.
 *
 * It is the same autocomplete and song lookup the Search screen uses — the
 * YouTube Music completions endpoint (fast, 120 ms debounce) and the songs of
 * the first results page (350 ms debounce) — but kept in its own ViewModel:
 * the Home field never has to open the Search screen to show anything, and the
 * Search screen's own state is left alone until the user actually goes there.
 */
@HiltViewModel
class HomeSearchViewModel @Inject constructor(
    private val repository: SearchRepository,
) : ViewModel() {

    private val _uiState = MutableStateFlow(HomeSearchUiState())
    val uiState: StateFlow<HomeSearchUiState> = _uiState.asStateFlow()

    private var queryJob: Job? = null
    private var songsJob: Job? = null

    /** Called on every keystroke of the Home search field. */
    fun onQueryChange(raw: String) {
        _uiState.update { it.copy(query = raw) }
        queryJob?.cancel()
        songsJob?.cancel()
        if (raw.isBlank()) {
            _uiState.update { it.copy(suggestions = emptyList(), songs = emptyList()) }
            return
        }
        // Fast completions: the same debounce the Search screen uses.
        queryJob = viewModelScope.launch {
            delay(SUGGEST_DEBOUNCE_MS)
            val suggestions = attempt { repository.getSuggestions(raw) }.orEmpty()
            if (_uiState.value.query == raw) {
                _uiState.update { it.copy(suggestions = suggestions.take(MAX_TEXT_SUGGESTIONS)) }
            }
        }
        // Songs of the first results page: they give the suggestions faces.
        songsJob = viewModelScope.launch {
            delay(SONGS_DEBOUNCE_MS)
            val songs = attempt { repository.search(SearchTab.TRACKS, raw) }.orEmpty()
            if (_uiState.value.query == raw) {
                _uiState.update { it.copy(songs = songs.take(MAX_SONG_SUGGESTIONS)) }
            }
        }
    }

    /** Empties the field's suggestions (after a search was opened from them). */
    fun clear() {
        queryJob?.cancel()
        songsJob?.cancel()
        _uiState.value = HomeSearchUiState()
    }

    private suspend fun <T> attempt(block: suspend () -> T): T? = try {
        block()
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (_: Exception) {
        null
    }

    private companion object {
        const val SUGGEST_DEBOUNCE_MS = 120L
        const val SONGS_DEBOUNCE_MS = 350L
        const val MAX_TEXT_SUGGESTIONS = 6
        const val MAX_SONG_SUGGESTIONS = 5
    }
}
