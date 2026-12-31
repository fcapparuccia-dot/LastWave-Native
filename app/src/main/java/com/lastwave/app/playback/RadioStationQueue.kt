package com.lastwave.app.playback

import com.lastwave.app.data.radio.RadioFavorite

/**
 * Coda delle stazioni FM.
 *
 * Una stazione da sola è una coda di un solo elemento: i tasti skip (volante,
 * auto, cuffie) non hanno dove saltare e restano muti. La coda vera è l'elenco
 * delle preferite col cuore, con la stazione scelta al suo posto, così avanti e
 * indietro passano alla preferita successiva o precedente. Una stazione senza
 * cuore apre la coda e le preferite la seguono.
 */
object RadioStationQueue {

    /** La coda da suonare e la posizione della stazione da cui partire. */
    data class Selection(val tracks: List<PlayableTrack>, val startIndex: Int)

    fun build(current: PlayableTrack, favorites: List<RadioFavorite>): Selection {
        val stations = favorites
            .map { it.toPlayableTrack() }
            .distinctBy { it.stationKey() }
        val index = stations.indexOfFirst { it.stationKey() == current.stationKey() }
        return if (index >= 0) {
            Selection(stations, index)
        } else {
            Selection(listOf(current) + stations, 0)
        }
    }

    /** La stazione si riconosce dall'id della directory; l'URL dello stream è il ripiego. */
    private fun PlayableTrack.stationKey(): String =
        radioStationUuid?.takeIf { it.isNotBlank() } ?: mediaIdKey()
}

/** True quando il brano è una stazione FM: il cuore va in Radio preferite e la
 *  coda sono le stazioni, non i brani. */
internal fun PlayableTrack.isRadioStation(): Boolean = !radioStationUuid.isNullOrBlank()
