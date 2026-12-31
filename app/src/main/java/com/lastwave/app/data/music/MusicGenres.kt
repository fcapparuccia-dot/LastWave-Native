package com.lastwave.app.data.music

/**
 * One tile of "Generi Musicali": the label the tile shows and the Last.fm tag
 * the queue behind it is built from (the two differ for the genres whose
 * Last.fm tag is not their plain name, e.g. "Lo Fi" → "lo-fi").
 */
internal data class MusicGenre(val label: String, val tag: String)

/**
 * The twelve genres of the old Home's genre list, in the order it listed them.
 * Both the phone's "Generi Musicali" screen (`ui/genres/MusicGenresScreen.kt`)
 * and the Android Auto Home node of the same name read this list, so the car
 * offers the phone's genres with the phone's tags and in the same order.
 */
internal val musicGenres: List<MusicGenre> = listOf(
    MusicGenre("Pop", "pop"),
    MusicGenre("Rock", "rock"),
    MusicGenre("Hip Hop", "hip-hop"),
    MusicGenre("Indie", "indie"),
    MusicGenre("Electronic", "electronic"),
    MusicGenre("R&B", "r&b"),
    MusicGenre("Metal", "metal"),
    MusicGenre("Jazz", "jazz"),
    MusicGenre("Classical", "classical"),
    MusicGenre("Lo Fi", "lo-fi"),
    MusicGenre("Country", "country"),
    MusicGenre("Alternative", "alternative"),
)
