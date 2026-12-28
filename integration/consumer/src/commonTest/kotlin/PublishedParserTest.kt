import io.github.alox1d.dateparser.DateParser
import io.github.alox1d.dateparser.DateOrder
import kotlin.test.*
import kotlin.time.Instant
import kotlinx.datetime.*

class PublishedParserTest {
    private val parser = DateParser()
    private val reference = Instant.parse("2024-02-28T10:15:00Z")
    private fun parse(text: String) = parser.parse(text, reference, TimeZone.UTC)

    @Test fun parsesFromPublishedCommonMetadata() {
        for (text in listOf("купить через 5 часов", "buy in 5 hours")) {
            assertEquals(Instant.parse("2024-02-28T15:15:00Z"), parse(text).single().instant)
        }
    }
    @Test fun englishCalendarAndClockForms() {
        for (text in listOf("Meet on December 31, 2026 at 5PM", "Meet on 31st Dec 2026 at 5 pm")) {
            val match = parse(text).single()
            assertEquals(LocalDateTime(2026, 12, 31, 17, 0), match.targetDate)
            assertEquals("Meet", match.remainingText)
        }
    }

    @Test fun anOrdinalDateKeepsTheNameAndHighlightsTheOriginalPhrase() {
        val text = "Call May on the 2nd of March 2027 at 5pm"
        val result = parser.parseDetailed(text, reference, TimeZone.UTC).single()
        assertEquals(Instant.parse("2027-03-02T17:00:00Z"), result.match.instant)
        assertEquals("Call May", result.match.remainingText)
        assertEquals("on the 2nd of March 2027 at 5pm", text.substring(result.matchedRanges.single()))
        assertTrue(result.hasExplicitDate && result.hasExplicitTime)
        assertEquals(parse(text).single(), result.match)
        assertTrue(parse("Call 31st of April at 5pm").isEmpty())
    }

    @Test fun firstWeekdayOfNextMonthFromPublishedArtifacts() {
        val timed = parse("Pay rent on the first Monday of next month at 5PM").single()
        assertEquals(LocalDateTime(2024, 3, 4, 17, 0), timed.targetDate)
        assertEquals("Pay rent", timed.remainingText)
        val named = parse("Call May 1st Monday of next month").single()
        assertEquals(LocalDateTime(2024, 3, 4, 10, 15), named.targetDate)
        assertEquals("Call May", named.remainingText)
    }
    @Test fun rejectsAmbiguousReminderHoursInPublishedArtifacts() {
        for (text in listOf(
            "Remind me tomorow at 7",
            "Buy milk tomorrow at 25",
            "Buy milk tomorrow 7, please",
            "🛒 Buy milk tomorrow 7 🥛"
        )) {
            assertTrue(parse(text).isEmpty(), text)
        }
        assertEquals(
            Instant.parse("2024-02-29T19:00:00Z"),
            parse("Buy milk tomorrow at 7pm").single().instant
        )
    }

    @Test fun distinguishesPartialInputFromRejectedAmbiguity() {
        assertTrue(parse("31.04").isEmpty())
        val partial = parse("tomorrow and 31.04").single()
        assertEquals(Instant.parse("2024-02-29T10:15:00Z"), partial.instant)
        assertEquals("31.04", partial.remainingText)
        assertTrue(parse("today at 12:00 and 02/03/2026").isEmpty())
    }

    @Test fun explicitUsAndEuropeanNumericOrder() {
        assertTrue(parse("03/04/2026").isEmpty())
        assertEquals(LocalDate(2026, 3, 4), parser.parse("03/04/2026", DateOrder.MDY, reference, TimeZone.UTC).single().targetDate.date)
        assertEquals(LocalDate(2026, 4, 3), parser.parse("03/04/2026", DateOrder.DMY, reference, TimeZone.UTC).single().targetDate.date)
    }
    @Test fun dateHintUsesTheStationCalendarWhenDeviceAndStationDaysDiffer() {
        val reference = Instant.parse("2026-11-08T23:30:00Z")
        val deviceZone = TimeZone.of("America/Los_Angeles")
        val stationZone = TimeZone.of("Europe/Berlin")
        assertEquals(DayOfWeek.SUNDAY, reference.toLocalDateTime(deviceZone).dayOfWeek)
        assertEquals(DayOfWeek.MONDAY, reference.toLocalDateTime(stationZone).dayOfWeek)

        val stationMatch = parser.parse("tomorrow", reference, stationZone).single()
        val deviceMatch = parser.parse("tomorrow", reference, deviceZone).single()
        assertEquals(LocalDate(2026, 11, 10), stationMatch.targetDate.date)
        assertEquals(LocalDate(2026, 11, 9), deviceMatch.targetDate.date)
        assertEquals(LocalTime(0, 30), stationMatch.targetDate.time)
        assertEquals(Instant.parse("2026-11-09T23:30:00Z"), stationMatch.instant)
        assertNull(stationMatch.endInstant)
        assertNull(stationMatch.recurrence)
    }

    @Test fun tomorrowRangeAndReminder() {
        val match = parse("Buy milk, tomorrow from 17:30 to 20:00").single()
        assertEquals(LocalDateTime(2024, 2, 29, 17, 30), match.targetDate)
        assertEquals(LocalDateTime(2024, 2, 29, 20, 0), match.endDate)
        assertEquals("Buy milk", match.remainingText)
    }
    @Test fun calendarCompoundRecurrence() {
        assertEquals(DateTimePeriod(months = 1, days = 2), parse("every 1 month and 2 days").single().recurrence)
        assertTrue(parse("every 0 days").isEmpty())
    }
    @Test fun dstEndRoundTrip() {
        val zone = TimeZone.of("America/New_York")
        val match = parser.parse("from 01:00 until 02:30", Instant.parse("2024-03-10T05:00:00Z"), zone).single()
        assertEquals(LocalDateTime(2024, 3, 10, 3, 30), match.endDate)
        assertEquals(match.endDate, match.endInstant?.toLocalDateTime(zone))
    }

    @Test fun editorRangesPreserveTitleWords() {
        val text = "Call tomorrow Ana at 08:15am"
        val hit = parser.parseDetailed(text, reference, TimeZone.UTC).single()
        assertEquals(listOf(5..12, 18..27), hit.matchedRanges)
        assertEquals(listOf("tomorrow", "at 08:15am"), hit.matchedRanges.map { text.substring(it) })
        assertEquals("Call Ana", hit.match.remainingText)
        assertTrue(hit.hasExplicitDate)
        assertTrue(hit.hasExplicitTime)

        val day = parser.parseDetailed("Review tomorrow", reference, TimeZone.UTC).single()
        val timed = parser.parseDetailed("Review tomorrow at 10:15am", reference, TimeZone.UTC).single()
        assertEquals(day.match.instant, timed.match.instant)
        assertTrue(day.hasExplicitDate)
        assertFalse(day.hasExplicitTime)
        assertTrue(timed.hasExplicitTime)
    }

    @Test fun preservesLogInBeforeARelativeDay() {
        val text = "Log in tomorrow"
        val hit = parser.parseDetailed(text, reference, TimeZone.UTC).single()
        assertEquals(Instant.parse("2024-02-29T10:15:00Z"), hit.match.instant)
        assertEquals("Log in", hit.match.remainingText)
        assertEquals("tomorrow", text.substring(hit.matchedRanges.single()))
        assertEquals(parse(text).single(), hit.match)

        val delay = parse("Call in 2 days").single()
        assertEquals(Instant.parse("2024-03-01T10:15:00Z"), delay.instant)
        assertEquals("Call", delay.remainingText)
    }

    @Test fun russianWholeHourIsExact() {
        val zone = TimeZone.of("America/Argentina/Buenos_Aires")
        val at1047 = Instant.parse("2026-12-16T13:47:36Z")
        val task = parser.parse("Вынести мусор завтра в 9 утра", at1047, zone).single()
        assertEquals(LocalDateTime(2026, 12, 17, 9, 0), task.targetDate)
        assertEquals(Instant.parse("2026-12-17T12:00:00Z"), task.instant)
        assertEquals("Вынести мусор", task.remainingText)

        val day = parser.parse("завтра", at1047, zone).single()
        assertEquals(LocalDateTime(2026, 12, 17, 10, 47, 36), day.targetDate)
    }
}
