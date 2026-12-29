package com.lastwave.app.ui.home

import com.lastwave.app.R
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class HomeGreetingTest {

    // --- Time-of-day greeting ---

    @Test
    fun greetingIsMorningFromFiveToTwelve() {
        assertEquals(R.string.feed_greeting_morning, greetingRes(5))
        assertEquals(R.string.feed_greeting_morning, greetingRes(9))
        assertEquals(R.string.feed_greeting_morning, greetingRes(12))
    }

    @Test
    fun greetingIsEveningFromThirteenToTwentyOne() {
        assertEquals(R.string.feed_greeting_evening, greetingRes(13))
        assertEquals(R.string.feed_greeting_evening, greetingRes(21))
    }

    @Test
    fun greetingIsNightFromTwentyTwoToFour() {
        assertEquals(R.string.feed_greeting_night, greetingRes(22))
        assertEquals(R.string.feed_greeting_night, greetingRes(23))
        assertEquals(R.string.feed_greeting_night, greetingRes(0))
        assertEquals(R.string.feed_greeting_night, greetingRes(4))
    }

    // --- Date line ---

    @Test
    fun todayLabelCapitalisesWeekdayAndMonth() {
        assertEquals(
            "Martedì 29 Dicembre",
            todayLabel(LocalDate.of(2026, 12, 29), Locale.ITALIAN),
        )
    }

    @Test
    fun todayLabelFollowsTheLocale() {
        assertEquals(
            "Tuesday 29 December",
            todayLabel(LocalDate.of(2026, 12, 29), Locale.ENGLISH),
        )
    }

    @Test
    fun todayLabelKeepsSingleDigitDaysUnpadded() {
        assertEquals(
            "Giovedì 1 Gennaio",
            todayLabel(LocalDate.of(2026, 1, 1), Locale.ITALIAN),
        )
    }
}
