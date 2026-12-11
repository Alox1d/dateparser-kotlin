package io.github.alox1d.dateparser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

class HalfHourDstTest {
    private val parser = DateParser()
    private val zone = TimeZone.of("Australia/Lord_Howe")

    @Test fun elapsedMinutesReachTheSecondOccurrenceOfTheSameWallTime() {
        // The clock moves back from 02:00 to 01:30. Both instants read 01:45 locally.
        val reference = Instant.parse("2024-04-06T14:45:12.123456789Z")
        for (text in listOf("in 30 minutes", "через 30 минут")) {
            val result = parser.parse(text, reference, zone).single()
            assertEquals(Instant.parse("2024-04-06T15:15:12.123456789Z"), result.instant, text)
            assertEquals(LocalDateTime(2024, 4, 7, 1, 45, 12, 123456789), result.targetDate, text)
        }
    }

    @Test fun calendarDayAndTwentyFourHoursDifferByHalfAnHourInSpring() {
        val reference = Instant.parse("2024-10-05T01:30:00Z") // Local noon before the change.
        val day = parser.parse("in 1 day", reference, zone).single()
        val hours = parser.parse("in 24 hours", reference, zone).single()

        assertEquals(Instant.parse("2024-10-06T01:00:00Z"), day.instant)
        assertEquals(LocalDateTime(2024, 10, 6, 12, 0), day.targetDate)
        assertEquals(Instant.parse("2024-10-06T01:30:00Z"), hours.instant)
        assertEquals(LocalDateTime(2024, 10, 6, 12, 30), hours.targetDate)
    }

    @Test fun rangeEndInsideTheSpringGapMovesForwardByThirtyMinutes() {
        val reference = Instant.parse("2024-10-05T13:30:00Z") // Local midnight on October 6.
        val range = parser.parse("from 01:45 until 02:15", reference, zone).single()

        assertEquals(Instant.parse("2024-10-05T15:15:00Z"), range.instant)
        assertEquals(LocalDateTime(2024, 10, 6, 1, 45), range.targetDate)
        assertEquals(Instant.parse("2024-10-05T15:45:00Z"), range.endInstant)
        assertEquals(LocalDateTime(2024, 10, 6, 2, 45), range.endDate)
    }
}
