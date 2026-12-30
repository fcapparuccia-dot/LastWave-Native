package com.lastwave.app.data.music

import java.text.Normalizer

/**
 * The podcast entry of YouTube Music's Home chip row, in one place: YouTube
 * Music lists it as "Podcasts" in some locales, as "Podcast" in others and with
 * its own accent ("Pódcast") in the ones that have one, so the chip row, the
 * podcast shelf, the Podcasts hero and the Home tiles all go through
 * [isPodcastChipTitle] and [isPodcastChip] instead of matching the title
 * themselves, and none of them can drift from the others.
 */

/** Params YouTube Music serves the podcast chip page with (it reads "feed_podcasts"). */
internal const val PODCAST_CHIP_PARAMS = "ggMPOg1mZWVkX3BvZGNhc3Rz"

/** The titles the podcast chip of the row goes by, accents stripped. */
private val PODCAST_CHIP_TITLES = listOf("Podcast", "Podcasts")

/** Marks left over by NFD decomposition: the accents of a letter. */
private val ACCENT_MARKS = Regex("\\p{Mn}+")

/**
 * True when [title] is the podcast chip of the Home row, whichever spelling the
 * locale uses ("Podcast", "Podcasts", "Pódcast"…), ignoring case, accents and
 * surrounding spaces.
 */
internal fun isPodcastChipTitle(title: String?): Boolean {
    val trimmed = title?.trim().orEmpty()
    if (trimmed.isEmpty()) return false
    val plain = Normalizer.normalize(trimmed, Normalizer.Form.NFD).replace(ACCENT_MARKS, "")
    return PODCAST_CHIP_TITLES.any { it.equals(plain, ignoreCase = true) }
}

/**
 * True when [chip] is the podcast chip of the Home row: by its title, or by the
 * params YouTube Music serves that page with, which stay the same even when a
 * locale gives the chip a name none of [PODCAST_CHIP_TITLES] covers.
 */
internal fun isPodcastChip(chip: HomeChip?): Boolean =
    chip != null && (isPodcastChipTitle(chip.title) || chip.params?.trim() == PODCAST_CHIP_PARAMS)

/**
 * The podcast chip as YouTube Music lists it, for when the row has not listed it
 * (the podcast shelf of the feed falls back to the same chip).
 */
internal fun podcastHomeChip(): HomeChip = HomeChip(title = "Podcasts", params = PODCAST_CHIP_PARAMS)
