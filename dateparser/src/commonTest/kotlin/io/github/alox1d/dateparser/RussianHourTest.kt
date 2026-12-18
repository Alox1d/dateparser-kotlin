package io.github.alox1d.dateparser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

class RussianHourTest {
    private val parser = DateParser()
    private val zone = TimeZone.of("America/Argentina/Buenos_Aires")
    private val reference = Instant.parse("2026-12-16T13:47:36Z") // 10:47:36 local
    private fun parse(text: String) = parser.parse(text, reference, zone).single()

    @Test fun morningHourIsIndependentOfTheReferenceMinute() {
        val text = "Вынести мусор завтра в 9 утра"
        for (clock in listOf("13:00:00", "13:15:00", "13:47:00", "13:47:36")) {
            val ref = Instant.parse("2026-12-16T${clock}Z")
            val match = parser.parse(text, ref, zone).single()
            assertEquals(LocalDateTime(2026, 12, 17, 9, 0), match.targetDate, clock)
            assertEquals(Instant.parse("2026-12-17T12:00:00Z"), match.instant, clock)
            assertEquals("Вынести мусор", match.remainingText)
            val detail = parser.parseDetailed(text, ref, zone).single()
            assertEquals(match, detail.match)
            assertEquals("завтра в 9 утра", text.substring(detail.matchedRanges.single()))
            assertTrue(detail.hasExplicitDate && detail.hasExplicitTime)
        }
    }

    @Test fun dayPartsRespectExplicitMinutesAndSeconds() {
        val day = parser.parseDetailed("завтра", reference, zone).single()
        assertEquals(LocalDateTime(2026, 12, 17, 10, 47, 36), day.match.targetDate)
        assertFalse(day.hasExplicitTime)
        assertEquals(LocalDateTime(2026, 12, 17, 9, 17, 36), parse("завтра в 09:17").targetDate)
        assertEquals(LocalDateTime(2026, 12, 17, 9, 17, 23), parse("завтра в 9:17:23 утра").targetDate)
        assertEquals(LocalDateTime(2026, 12, 17, 19, 0), parse("завтра в 7 вечера").targetDate)
        assertEquals(LocalDateTime(2026, 12, 17, 14, 0), parse("завтра в 2 часа дня").targetDate)
    }

    @Test fun relativeDatesUseTheFixedHourWithoutRoundingDurations() {
        assertEquals(LocalDateTime(2026, 12, 16, 19, 47, 36), parse("через 9 часов").targetDate)
        assertEquals(LocalDateTime(2026, 12, 18, 10, 47, 36), parse("через 2 дня").targetDate)
        assertEquals(LocalDateTime(2026, 12, 18, 9, 0), parse("через 2 дня в 9 утра").targetDate)
    }

    @Test fun rangeRolloverUsesTheWholeHourAtEitherEndpoint() {
        val sameDay = parse("с 9 утра до 9:17")
        assertEquals(LocalDateTime(2026, 12, 16, 9, 0), sameDay.targetDate)
        assertEquals(LocalDateTime(2026, 12, 16, 9, 17), sameDay.endDate)
        val overnight = parse("с 9:17 до 9 утра")
        assertEquals(LocalDateTime(2026, 12, 17, 9, 0), overnight.endDate)
    }

    @Test fun recurringMorningKeepsItsIntervalWithoutRollingForward() {
        val match = parse("каждые 2 дня в 9 часов утра")
        assertEquals(2, match.recurrence?.days)
        assertEquals(LocalDateTime(2026, 12, 16, 9, 0), match.targetDate)
    }
}
