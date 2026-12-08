package io.github.alox1d.dateparser

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class WeekdayRangeTest {
    private val parser = DateParser()

    @Test fun resolvesBothEnglishWeekdaysFromTheOriginalCalendarReference() {
        assertRange("from Friday to Monday", "2026-03-31T10:15:00Z",
            "2026-04-03T10:15:00Z", "2026-04-06T10:15:00Z")
        assertRange("from Friday at 19:00 until Monday", "2026-12-30T10:15:00Z",
            "2027-01-01T19:00:00Z", "2027-01-04T19:00:00Z")
        assertRange("from 3 April 2026 to Monday", "2026-03-31T10:15:00Z",
            "2026-04-03T10:15:00Z", "2026-04-06T10:15:00Z")
    }

    @Test fun handlesRussianGenitiveWeekdaysOnlyInACompleteRange() {
        val reference = "2026-03-10T10:15:00Z"
        val dated = assertRange("Встреча с пятницы в 17:30 до понедельника в 19:30", reference,
            "2026-03-13T17:30:00Z", "2026-03-16T19:30:00Z")
        assertEquals("Встреча", dated.remainingText)
        assertRange("Встреча с пятницы (17:30) до понедельника (19:30)", reference,
            "2026-03-13T17:30:00Z", "2026-03-16T19:30:00Z")
        assertRange("Встреча с 13.03.2026 до понедельника", reference,
            "2026-03-13T10:15:00Z", "2026-03-16T10:15:00Z")
        assertRange("Встреча с воскресенья до среды", "2026-03-28T10:15:00Z",
            "2026-03-29T10:15:00Z", "2026-04-01T10:15:00Z")
        assertTrue(parser.parse("работа без пятницы", Instant.parse(reference), TimeZone.UTC).isEmpty())
    }

    @Test fun rejectsInvalidClocksOnRussianWeekdayEndpoints() {
        val reference = Instant.parse("2026-03-10T10:15:00Z")
        val invalid = listOf(
            "с пятницы 25:00 до понедельника",
            "с пятницы до понедельника -17:30",
            "с пятницы (25:00) до понедельника",
            "с пятницы до понедельника (25:00)",
            "с пятницы −17:30 до понедельника",
            "с пятницы до понедельника −17:30"
        )
        for (text in invalid) {
            assertTrue(parser.parse(text, reference, TimeZone.UTC).isEmpty(), text)
        }
    }

    @Test fun preservesWallClockTimesAcrossADaylightSavingTransition() {
        assertRange("from Friday at 17:30 to Monday at 19:30", "2026-03-26T14:00:00Z",
            "2026-03-27T16:30:00Z", "2026-03-30T17:30:00Z", TimeZone.of("Europe/Berlin"))
    }

    @Test fun rejectsAnInvertedWeekdayButPreservesClockOnlyRollover() {
        val reference = "2026-03-31T10:15:00Z"
        assertTrue(parser.parse("from 9 April 2026 to Monday", Instant.parse(reference), TimeZone.UTC).isEmpty())
        assertRange("from Friday at 19:00 to 03:00", reference,
            "2026-04-03T19:00:00Z", "2026-04-04T03:00:00Z")
        assertRange("from Friday at 17:30 to Friday at 19:30", reference,
            "2026-04-03T17:30:00Z", "2026-04-03T19:30:00Z")
    }

    private fun assertRange(
        text: String,
        reference: String,
        start: String,
        end: String,
        zone: TimeZone = TimeZone.UTC
    ): DateMatch {
        val matches = parser.parse(text, Instant.parse(reference), zone)
        assertEquals(1, matches.size, text)
        return matches.single().also {
            assertEquals(Instant.parse(start), it.instant, text)
            assertEquals(Instant.parse(end), it.endInstant, text)
        }
    }
}
