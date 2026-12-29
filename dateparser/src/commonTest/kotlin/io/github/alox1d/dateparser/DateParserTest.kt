package io.github.alox1d.dateparser

import kotlin.test.*
import kotlin.time.Instant
import kotlinx.datetime.*

class DateParserTest {
    private val parser = DateParser()
    private val reference = Instant.parse("2024-02-28T10:15:00Z")
    private val utc = TimeZone.UTC
    private fun parse(text: String) = parser.parse(text, reference, utc)

    @Test fun clockTimeInRussianAndEnglish() {
        for (text in listOf("встреча в 17:30", "meeting at 17:30", "17:30", "17:30 встреча")) {
            assertEquals(LocalDateTime(2024, 2, 28, 17, 30, 0), parse(text).single().targetDate, text)
        }
    }
    @Test fun explicitDateAndLeapDay() {
        for (text in listOf("встреча 29.02.2024", "29.02.2024 meeting")) {
            assertEquals(LocalDate(2024, 2, 29), parse(text).single().targetDate.date, text)
        }
    }
    @Test fun relativeHoursInBothLanguages() {
        for (text in listOf("купить через 5 часов", "buy in 5 hours")) {
            assertEquals(Instant.parse("2024-02-28T15:15:00Z"), parse(text).single().instant, text)
        }
    }
    @Test fun relativeDaysCrossLeapDayAndYearBoundary() {
        for (text in listOf("завтра", "tomorrow")) {
            assertEquals(LocalDate(2024, 2, 29), parse(text).single().targetDate.date, text)
            assertEquals(LocalDate(2025, 1, 1), parser.parse(text, Instant.parse("2024-12-31T10:15:00Z"), utc).single().targetDate.date)
        }
    }
    @Test fun absentEndAndRecurrenceRemainAbsent() {
        val match = parse("meeting at 17:30").single()
        assertNull(match.endDate)
        assertNull(match.endInstant)
        assertNull(match.recurrence)
        assertTrue(match.remainingText.contains("meeting", ignoreCase = true))
    }
    @Test fun monthlyAndYearlyRecurrenceKeepCalendarUnits() {
        for (text in listOf("каждый месяц", "every month")) assertEquals(1, parse(text).single().recurrence?.months, text)
        for (text in listOf("каждый год", "every year")) assertEquals(1, parse(text).single().recurrence?.years, text)
    }
    @Test fun emptyWhitespaceAndOrdinaryTextHaveNoDate() {
        for (text in listOf("", "  ", "\n\t", "buy milk", "купить молоко")) assertTrue(parse(text).isEmpty(), text)
    }
    @Test fun whitespaceDoesNotCreateEmptyTokens() {
        assertEquals(LocalDateTime(2024, 2, 28, 17, 30, 0), parse("  встреча\n\tв   17:30  ").single().targetDate)
    }
    @Test fun unicodeSpaceSeparatorsMatchOrdinarySpaces() {
        val phrases = listOf(
            "Call Alice tomorrow at 7pm",
            "Call Alice tomorrow at 7 pm",
            "Позвонить завтра в 19:00",
            "every 90 minutes at 7pm",
            "from 28 February 2028 to 29 February 2028"
        )
        for (phrase in phrases) {
            val expected = parse(phrase)
            assertTrue(expected.isNotEmpty(), phrase)
            for (separator in listOf('\u00A0', '\u1680', '\u2007', '\u2009', '\u202F', '\u205F', '\u3000')) {
                assertEquals(expected, parse(phrase.replace(' ', separator)), "U+${separator.code.toString(16)}: $phrase")
            }
        }
    }

    @Test fun unicodeSpaceSeparatorsDoNotHideInvalidRecurrences() {
        assertTrue(parse("every\u00A00\u00A0days\u00A0at\u00A07pm").isEmpty())
    }

    @Test fun impossibleDatesAndOverflowingNumbersDoNotBecomeDates() {
        for (text in listOf("31.02.2024", "00.01.2024", "999999999999999999999 hours")) assertTrue(parse(text).isEmpty(), text)
    }
    @Test fun invalidYearlessDotDateDoesNotBecomeAClockOnTheReferenceDay() {
        val nonLeap = Instant.parse("2026-03-10T10:15:00Z")
        for (text in listOf("Meet 31.04 at 7pm", "Встреча 31.04 в 19:00", "Meet 29.02 at 7pm")) {
            assertTrue(parser.parse(text, nonLeap, utc).isEmpty(), text)
        }
    }

    @Test fun yearlessDotRangeEndUsesTheStartYearForLeapDay() {
        val nonLeap = Instant.parse("2026-03-10T10:15:00Z")
        for (text in listOf(
            "from 28.02.2028 to 29.02",
            "from 28.02.2028 at 10:00 to 29.02",
            "from 28.02.2028 10:00 to 29.02",
            "с 28.02.2028 до 29.02"
        )) {
            val leap = parser.parse(text, nonLeap, utc).single()
            assertEquals(LocalDate(2028, 2, 29), leap.endDate?.date, text)
        }
        assertTrue(parser.parse("from 28.02.2026 to 29.02", nonLeap, utc).isEmpty())
    }

    @Test fun rangeEndWeekdayUsesTheYearOfTheStart() {
        val reference = Instant.parse("2026-03-10T10:15:00Z")
        for (start in listOf("1 March 2027", "March 1 2027", "2027-03-01", "01.03.2027", "01/03/2027")) {
            val valid = "from $start to Tuesday 2 March"
            val match = parser.parse(valid, DateOrder.DMY, reference, utc).single()
            assertEquals(LocalDate(2027, 3, 2), match.endDate?.date, valid)
            val invalid = "from $start to Monday 2 March"
            assertTrue(parser.parse(invalid, DateOrder.DMY, reference, utc).isEmpty(), invalid)
        }
        val ymd = parser.parse("from 2027/03/01 to Tuesday 2 March", DateOrder.YMD, reference, utc).single()
        assertEquals(LocalDate(2027, 3, 2), ymd.endDate?.date)
        val leap = parser.parse("from 28 February 2028 to Tuesday 29 February", reference, utc).single()
        assertEquals(LocalDate(2028, 2, 29), leap.endDate?.date)
    }

    @Test fun rangeEndUsesStartYearAfterMidnightCarry() {
        val reference = Instant.parse("2028-03-10T10:15:00Z")
        val start = "from 31.12.2027 at 24:30 to "
        for ((end, expected) in listOf(
            "29 February" to LocalDateTime(2028, 2, 29, 0, 30),
            "29/02" to LocalDateTime(2028, 2, 29, 0, 30),
            "Saturday 1 January at 10:00" to LocalDateTime(2028, 1, 1, 10, 0),
            "Monday 1 January 2029 at 10:00" to LocalDateTime(2029, 1, 1, 10, 0)
        )) {
            val text = start + end
            assertEquals(expected, parser.parse(text, reference, utc).single().endDate, text)
            assertEquals(expected, parser.parseDetailed(text, reference, utc).single().match.endDate, text)
        }
        val invalid = start + "Friday 1 January at 10:00"
        assertTrue(parser.parse(invalid, reference, utc).isEmpty())
        assertTrue(parser.parseDetailed(invalid, reference, utc).isEmpty())
    }

    @Test fun namedAndSlashLeapRangeEndsInheritTheStartYear() {
        val nonLeap = Instant.parse("2026-03-10T10:15:00Z")
        for (text in listOf(
            "from 28 February 2028 to 29 February",
            "from February 28 2028 to February 29",
            "from 28 February 2028 at 10am until 29 February",
            "from 28.02.2028 at 10:00 to 29/02",
            "from 2028-02-28 to 29/02",
            "from 2028-02-28 10:00 to 29/02",
            "с 28.02.2028 в 10:00 до 29/02"
        )) {
            val match = parser.parse(text, nonLeap, utc).single()
            assertEquals(LocalDate(2028, 2, 28), match.targetDate.date, text)
            assertEquals(LocalDate(2028, 2, 29), match.endDate?.date, text)
        }
    }

    @Test fun yearlessLeapDateNeedsAValidCalendarContext() {
        val nonLeap = Instant.parse("2026-03-10T10:15:00Z")
        for (text in listOf(
            "from 28 February 2026 to 29 February",
            "from 2026-02-28 to 29/02",
            "Meet on 29 February at 7pm",
            "Meet on 29/02 at 7pm",
            "Walk from the office to 29 February at 7pm",
            "Report received-from 28 February 2028 to 29 February",
            "Report received.from 28 February 2028 to 29 February",
            "from 28 February to 29 February at 7pm"
        )) {
            assertTrue(parser.parse(text, nonLeap, utc).isEmpty(), text)
        }
        val separate = parser.parse("Price 29.02 and call tomorrow at 7pm", nonLeap, utc).single()
        assertEquals("Price 29.02 and call", separate.remainingText)
        assertEquals(LocalDateTime(2026, 3, 11, 19, 0), separate.targetDate)
    }

    @Test fun invalidYearlessDotRangeStartDoesNotLeaveAStandaloneEnd() {
        assertTrue(parse("from 31.04 to 01.05").isEmpty())
    }

    @Test fun independentClockAndOrdinaryDottedClockKeepTheirMeaning() {
        val separate = parse("Price 31.04 and call tomorrow at 7pm").single()
        assertEquals(LocalDateTime(2024, 2, 29, 19, 0), separate.targetDate)
        assertEquals("Price 31.04 and call", separate.remainingText)
        assertEquals(LocalDateTime(2024, 2, 28, 17, 30), parse("Meet at 17.30").single().targetDate)
    }

    @Test fun overflowingRelativePeriodsReturnNoMatch() {
        for (text in listOf(
            "Remind me in 153722868 minutes",
            "Через 153722868 минут напомнить",
            "Remind me in -153722868 minutes",
            "Remind me after 2562048 hours at 7pm",
            "Remind me in 2500000 hours and 10000000 minutes"
        )) {
            assertTrue(parse(text).isEmpty(), text)
        }
        assertEquals(Instant.parse("2024-02-28T11:45:00Z"), parse("Remind me in 90 minutes").single().instant)
    }

    @Test fun explicitTimezoneDoesNotLeakAcrossCalls() {
        val moscow = TimeZone.of("Europe/Moscow")
        assertEquals(Instant.parse("2024-02-28T14:30:00Z"), parser.parse("17:30", reference, moscow).single().instant)
        assertEquals(Instant.parse("2024-02-28T17:30:00Z"), parse("17:30").single().instant)
        assertEquals(Instant.parse("2024-02-28T14:30:00Z"), parser.parse("17:30", reference, moscow).single().instant)
    }
    @Test fun relativeHoursAreElapsedAcrossSpringDst() {
        val zone = TimeZone.of("America/New_York")
        val result = parser.parse("in 5 hours", Instant.parse("2024-03-10T05:30:00Z"), zone).single()
        assertEquals(Instant.parse("2024-03-10T10:30:00Z"), result.instant)
    }
    @Test fun relativeMonthClampsToLastDay() {
        val result = parser.parse("in 1 month", Instant.parse("2024-01-31T10:15:00Z"), utc).single()
        assertEquals(LocalDateTime(2024, 2, 29, 10, 15, 0), result.targetDate)
    }
    @Test fun recurrenceIntervalsAndExplicitEndDate() {
        for (text in listOf("every 2 days", "каждые 2 дня")) assertEquals(2, parse(text).singleOrNull()?.recurrence?.days, text)
        assertEquals(14, parse("every 2 weeks").singleOrNull()?.recurrence?.days)
        assertEquals(2, parse("every 2 months").singleOrNull()?.recurrence?.months)
        assertEquals(2, parse("every 2 years").singleOrNull()?.recurrence?.years)
        val range = parse("с 17:30 до 20:00").single()
        assertEquals(LocalDateTime(2024, 2, 28, 17, 30, 0), range.targetDate)
        assertEquals(LocalDateTime(2024, 2, 28, 20, 0, 0), range.endDate)
    }
    @Test fun injectedClockIsReadOnlyOncePerCall() {
        var reads = 0
        val clock = object : kotlin.time.Clock {
            override fun now(): Instant { reads++; return reference }
        }
        val match = DateParser(clock).parse("in 5 hours", timeZone = utc).single()
        assertEquals(Instant.parse("2024-02-28T15:15:00Z"), match.instant)
        assertEquals(1, reads)
    }
    @Test fun calendarDaysKeepWallTimeAcrossDst() {
        val zone = TimeZone.of("America/New_York")
        val result = parser.parse("in 1 day", Instant.parse("2024-03-09T17:00:00Z"), zone).single()
        assertEquals(Instant.parse("2024-03-10T16:00:00Z"), result.instant)
    }
    @Test fun literalMatchingKeepsExactWordsAndHonorsFractionalFuzzyLimits() {
        val today = LocalDate(2024, 2, 28)
        val tomorrow = LocalDate(2024, 2, 29)
        for (text in listOf("tomorrow", "завтра")) {
            val exact = parser.parse(text, reference, utc, ParseOptions(errorLimit = 0.0)).single()
            assertEquals(tomorrow, exact.targetDate.date, text)
        }
        for (text in listOf("Call Alice tomorow at 17:30", "Купить молоко зватра в 19:00")) {
            val belowOneEdit = parser.parse(text, reference, utc, ParseOptions(errorLimit = 0.99)).single()
            assertEquals(today, belowOneEdit.targetDate.date, text)
            assertEquals(tomorrow, parse(text).single().targetDate.date, text)
        }
    }
    @Test fun thresholdOptionsRejectInvalidValues() {
        assertFailsWith<IllegalArgumentException> { ParseOptions(errorLimit = Double.NaN) }
        assertFailsWith<IllegalArgumentException> { ParseOptions(minimumPrevalence = -1.0) }
    }
}
