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

    @Test fun dayPartKeepsClockUnitsOutOfTheRelativeOffset() {
        val text = "через 2 дня в 9 часов 20 минут утра"
        val onTheHour = Instant.parse("2026-12-16T13:00:00Z")
        assertEquals(LocalDateTime(2026, 12, 18, 9, 20), parser.parse(text, onTheHour, zone).single().targetDate)
        assertEquals(LocalDateTime(2026, 12, 18, 9, 20, 36), parse(text).targetDate)
        assertEquals(LocalDateTime(2026, 12, 18, 9, 20, 36), parse("через 2 дня утром в 9 часов 20 минут").targetDate)
        assertEquals(
            LocalDateTime(2026, 12, 18, 21, 20, 15),
            parse("через 2 дня в 9 часов 20 минут 15 секунд вечера").targetDate
        )
        // Minutes before the clock shift the reference across midnight.
        val late = Instant.parse("2026-12-17T02:47:36Z")
        val shifted = parser.parse("через 2 дня 30 минут в 9 часов утра", late, zone).single()
        assertEquals(LocalDateTime(2026, 12, 19, 9, 0), shifted.targetDate)
    }

    @Test fun durationAndClockCanBothSupplyMinutesAndSeconds() {
        val early = Instant.parse("2026-12-16T13:30:36Z")
        val late = Instant.parse("2026-12-17T02:47:36Z") // 23:47:36 local
        for ((ref, day) in listOf(early to 18, late to 19)) {
            for ((phrase, second) in listOf(
                "через 2 дня 30 минут в 9 часов 20 минут утра" to 36,
                "через 2 дня 30 минут в 09:20" to 36,
                "через 2 дня 30 минут 15 секунд в 09:20:05" to 5,
                "через 2 дня 30 минут 15 секунд в 9 часов 20 минут 5 секунд утра" to 5
            )) {
                val text = "Оплатить $phrase"
                val detail = parser.parseDetailed(text, ref, zone).single()
                assertEquals(LocalDateTime(2026, 12, day, 9, 20, second), detail.match.targetDate, text)
                assertEquals("Оплатить", detail.match.remainingText)
                assertEquals(phrase, text.substring(detail.matchedRanges.single()))
                assertTrue(detail.hasExplicitDate && detail.hasExplicitTime)
            }
        }
    }

    @Test fun durationAndClockInDifferentRemindersStaySeparate() {
        val text = "Встреча через 30 минут. В 9 часов 20 минут утра Позвонить"
        val matches = parser.parseDetailed(text, reference, zone)
        assertEquals(listOf("Встреча", "Позвонить"), matches.map { it.match.remainingText })
        assertEquals(
            listOf(LocalDateTime(2026, 12, 16, 11, 17, 36), LocalDateTime(2026, 12, 16, 9, 20, 36)),
            matches.map { it.match.targetDate }
        )
        assertEquals(
            listOf("через 30 минут", "В 9 часов 20 минут утра"),
            matches.map { text.substring(it.matchedRanges.single()) }
        )
    }

    @Test fun clockMinutesDoNotChangeTheRecurrenceInterval() {
        val match = parse("каждые 2 дня в 9 часов 20 минут утра")
        assertEquals(2, match.recurrence?.days)
        assertEquals(0, match.recurrence?.minutes)
        assertEquals(LocalDateTime(2026, 12, 16, 9, 20, 36), match.targetDate)
    }

    @Test fun minutesBeforeTheHourStayWithTheClockOnARelativeDate() {
        for (clock in listOf("без 15 минут 9 утра", "в без 15 9 утра", "15 минут без 9 утра")) {
            assertEquals(LocalDateTime(2026, 12, 18, 8, 45, 36), parse("через 2 дня $clock").targetDate, clock)
        }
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
