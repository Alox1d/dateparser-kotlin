package io.github.alox1d.dateparser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class CompoundRelativeOffsetTest {
    private val parser = DateParser()
    private val reference = Instant.parse("2024-01-31T10:15:21Z")
    private fun parse(text: String) = parser.parse(text, reference, TimeZone.UTC)

    @Test fun repeatedMonthsApplyOneCalendarOffsetBeforeClamping() {
        // Adding a month twice through February would lose the 31st.
        val match = parse("Plan in 1 month and 1 month at 5pm").single()
        assertEquals(Instant.parse("2024-03-31T17:00:00Z"), match.instant)
        assertEquals("Plan", match.remainingText)
        assertNull(match.recurrence)
    }

    @Test fun adjacentMonthCountsKeepTheTitleAndTheWholeOffset() {
        for ((text, title) in listOf(
            "Продлить через 1 месяц 2 месяца" to "Продлить",
            "Review in 1M 2M" to "Review"
        )) {
            val match = parse(text).single()
            assertEquals(Instant.parse("2024-04-30T10:15:21Z"), match.instant, text)
            assertEquals(title, match.remainingText, text)
        }
    }

    @Test fun weeksAndDaysFormOneReminder() {
        val meeting = parse("Meet after 1 week and 2 days at 5pm").single()
        assertEquals(Instant.parse("2024-02-09T17:00:00Z"), meeting.instant)
        assertEquals("Meet", meeting.remainingText)
        val call = parse("Звонок через 1 неделю 2 дня").single()
        assertEquals(Instant.parse("2024-02-09T10:15:21Z"), call.instant)
        assertEquals("Звонок", call.remainingText)
    }

    @Test fun repeatedHoursCanSurroundAnotherUnit() {
        val match = parse("Call in 1 hour and 2 days and 3 hours").single()
        assertEquals(Instant.parse("2024-02-02T14:15:21Z"), match.instant)
        assertEquals("Call", match.remainingText)
    }

    @Test fun separateCuesKeepBothRemindersEvenWhenTheyCoincide() {
        val matches = parse("Plan in 1 week and 2 days and Pay in 9 days")
        assertEquals(listOf("Pay", "Plan"), matches.map { it.remainingText }.sorted())
        assertTrue(matches.all { it.instant == Instant.parse("2024-02-09T10:15:21Z") })
    }

    @Test fun relativeHoursDoNotAbsorbAClockInTheNextReminder() {
        for (text in listOf(
            "Встреча через 1 час. В 15 часов Позвонить",
            "Встреча через 1 час, в 15 часов Позвонить"
        )) {
            val matches = parse(text)
            assertEquals(
                listOf(
                    "Встреча" to Instant.parse("2024-01-31T11:15:21Z"),
                    "Позвонить" to Instant.parse("2024-01-31T15:15:21Z")
                ),
                matches.map { it.remainingText to it.instant },
                text
            )
        }
    }

    @Test fun aPeriodSeparatesTheNextDayCountFromAWeekOffset() {
        val expected = parse("Plan in 1 week") + parse("2 days off")
        assertEquals(2, expected.size)
        assertEquals(expected, parse("Plan in 1 week. 2 days off"))
    }

    @Test fun overflowingSumCannotLeaveAnUnrelatedClock() {
        assertTrue(parse("in 2147483647 days and 1 day at 7pm").isEmpty())
    }
}
