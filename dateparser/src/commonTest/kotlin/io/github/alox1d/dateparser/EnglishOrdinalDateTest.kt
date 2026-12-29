package io.github.alox1d.dateparser

import kotlin.test.*
import kotlin.time.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

class EnglishOrdinalDateTest {
    private val parser = DateParser()
    private val reference = Instant.parse("2026-11-27T14:00:00Z")

    private fun details(text: String): List<DetailedDateMatch> {
        val matches = parser.parseDetailed(text, reference, TimeZone.UTC)
        assertEquals(parser.parse(text, reference, TimeZone.UTC), matches.map { it.match }, text)
        return matches
    }

    @Test fun wholeOrdinalPhraseKeepsTheOriginalSpellingAndOffsets() {
        for (phrase in listOf(
            "2nd of March 2027 at 5pm",
            "on the 2ND\u00a0OF\u202fMar. 2027 at 17:00",
            "on Tuesday, the 2nd of March, 2027 at 5 pm"
        )) {
            val text = "📅 Call Ana $phrase"
            val result = details(text).single()
            assertEquals(Instant.parse("2027-03-02T17:00:00Z"), result.match.instant, text)
            assertEquals("📅 Call Ana", result.match.remainingText, text)
            assertEquals(listOf(text.indexOf(phrase)..text.lastIndex), result.matchedRanges, text)
            assertTrue(result.hasExplicitDate && result.hasExplicitTime, text)
        }
    }

    @Test fun omittedYearUsesTheReferenceYearEvenWhenTheDateIsPast() {
        val timed = details("Call 2nd of March at 17:00").single()
        assertEquals(LocalDateTime(2026, 3, 2, 17, 0), timed.match.targetDate)
        assertEquals("Call", timed.match.remainingText)
        assertTrue(timed.hasExplicitDate && timed.hasExplicitTime)
        val untimed = details("Call 21st of Jan").single()
        assertEquals(LocalDateTime(2026, 1, 21, 14, 0), untimed.match.targetDate)
        assertTrue(untimed.hasExplicitDate)
        assertFalse(untimed.hasExplicitTime)
    }

    @Test fun aNameCannotConsumeTheDayOfAnAlreadyRecognizedDate() {
        for (name in listOf("May", "June", "April")) {
            for (date in listOf(
                "2nd March 2027", "2nd of March 2027", "on the 2nd of March 2027", "2 March 2027",
                "2.03.2027", "2027-03-02"
            )) {
                val text = "Call $name $date at 5pm"
                val result = details(text).single()
                assertEquals(LocalDateTime(2027, 3, 2, 17, 0), result.match.targetDate, text)
                assertEquals("Call $name", result.match.remainingText, text)
                assertEquals("$date at 5pm", text.substring(result.matchedRanges.single()), text)
            }
        }
        assertEquals(LocalDate(2027, 5, 2), details("Call May 2nd 2027").single().match.targetDate.date)
    }

    @Test fun aNameBeforeASlashDateIsPartOfTheTitle() {
        val result = details("Call May 13/04/2027 at 5pm").single()
        assertEquals(Instant.parse("2027-04-13T17:00:00Z"), result.match.instant)
        assertEquals("Call May", result.match.remainingText)
        assertTrue(details("Call May 03/04/2027 at 5pm").isEmpty())
    }

    @Test fun aNameBeforeAClockIsPartOfTheTitle() {
        for (clock in listOf("5:30pm", "17:30")) {
            val text = "Call May $clock"
            val result = details(text).single()
            assertEquals(Instant.parse("2026-11-27T17:30:00Z"), result.match.instant, text)
            assertEquals("Call May", result.match.remainingText, text)
            assertEquals(clock, text.substring(result.matchedRanges.single()), text)
            assertFalse(result.hasExplicitDate)
        }
    }

    @Test fun aNameBeforeASpacedAmPmClockStaysInTheTitle() {
        for ((clock, expected) in listOf(
            "7 pm" to "2026-11-27T19:00:00Z",
            "9 A.M." to "2026-11-27T09:00:00Z",
            "12\u00a0am" to "2026-11-27T00:00:00Z",
            "12 pM" to "2026-11-27T12:00:00Z"
        )) {
            val text = "Call May $clock"
            val result = details(text).single()
            assertEquals(Instant.parse(expected), result.match.instant, text)
            assertEquals("Call May", result.match.remainingText, text)
            assertEquals(listOf(9..text.lastIndex), result.matchedRanges, text)
            assertFalse(result.hasExplicitDate, text)
            assertTrue(result.hasExplicitTime, text)
        }
        for (invalid in listOf("0 am", "13 pm")) {
            assertTrue(details("Call May $invalid").isEmpty(), invalid)
        }
    }

    @Test fun aNameBetweenTheDateAndClockKeepsBothSourceRanges() {
        val result = details("📅 Call tomorrow May 7\u202fpm").single()
        assertEquals(Instant.parse("2026-11-28T19:00:00Z"), result.match.instant)
        assertEquals("📅 Call May", result.match.remainingText)
        assertEquals(listOf(8..15, 21..24), result.matchedRanges)
        assertTrue(result.hasExplicitDate && result.hasExplicitTime)
    }

    @Test fun aSeparateClockOrLongerWordDoesNotHideTheCalendarDay() {
        for (text in listOf("May 7 8 pm", "May 7 at 8 pm", "7 May 8 pm")) {
            val result = details(text).single()
            assertEquals(LocalDateTime(2026, 5, 7, 20, 0), result.match.targetDate, text)
            assertTrue(result.hasExplicitDate && result.hasExplicitTime, text)
        }
        val result = details("May 7 PMO meeting").single()
        assertEquals(LocalDate(2026, 5, 7), result.match.targetDate.date)
        assertEquals("PMO meeting", result.match.remainingText)
        assertTrue(result.hasExplicitDate && !result.hasExplicitTime)
    }

    @Test fun aMeridiemCannotTurnAnInvalidNamedDateIntoAnotherMatch() {
        for (text in listOf("February30 pm tomorrow", "Friday May 7 PM meeting")) {
            assertTrue(details(text).isEmpty(), text)
        }
    }

    @Test fun aCalendarMonthCannotSupplyTheHourForALoneMeridiem() {
        for (text in listOf("7 May PM", "7th of May P.M.", "May 7th PM")) {
            assertTrue(details(text).isEmpty(), text)
        }
    }

    @Test fun fromAndToInATitleDoNotMakeNamesIntoRangeEndpoints() {
        for ((text, title) in listOf(
            "Send from Sam to May 7 pm" to "Send from Sam to May",
            "Send from May 7 pm to Sam" to "Send from May to Sam"
        )) {
            val result = details(text).single()
            assertEquals(Instant.parse("2026-11-27T19:00:00Z"), result.match.instant, text)
            assertEquals(title, result.match.remainingText, text)
            assertEquals("7 pm", text.substring(result.matchedRanges.single()), text)
            assertNull(result.match.endDate, text)
        }
    }

    @Test fun aClockRangeAfterANameCanCrossMidnight() {
        val result = details("Call May 11 pm until 1 am").single()
        assertEquals(Instant.parse("2026-11-27T23:00:00Z"), result.match.instant)
        assertEquals(Instant.parse("2026-11-28T01:00:00Z"), result.match.endInstant)
        assertEquals("Call May", result.match.remainingText)
        assertEquals(listOf(9..24), result.matchedRanges)
        assertTrue(!result.hasExplicitDate && result.hasExplicitTime)
    }

    @Test fun anAmbiguousMeridiemCannotLeaveAPartialCalendarRange() {
        for (text in listOf(
            "from May 4 to May 7 PM", "from May 7 pm until May 9",
            "from 4 May to May 7 PM", "from May 7 pm to 8 pm",
            "from 17.30 to May 7 pm", "from May 7 pm to 17.30",
            "from (8 pm) to May 7 pm", "from May 7 pm to (8 pm)"
        )) {
            assertTrue(details(text).isEmpty(), text)
        }
        val range = details("from May 4 to May 7 8 pm").single()
        assertEquals(LocalDateTime(2026, 5, 4, 14, 0), range.match.targetDate)
        assertEquals(LocalDateTime(2026, 5, 7, 20, 0), range.match.endDate)
    }

    @Test fun invalidOrdinalsAndYearsDoNotLeaveJustTheClock() {
        for (date in listOf(
            "31st of April", "29th of February", "2th of March", "11st of March", "0th of March",
            "Wednesday, the 2nd of March 2027", "2nd of Mar., 26", "2nd of March, −2027",
            "2nd of March, +2027", "2nd of March 0000", "2nd of March 02027", "March 2nd, 02027"
        )) {
            assertTrue(details("Call $date at 5pm").isEmpty(), date)
        }
    }

    @Test fun theConnectorNeedsSpacesAndABareHourIsStillAmbiguous() {
        assertEquals(LocalDate(2026, 3, 2), details("2 of March").single().match.targetDate.date)
        for (text in listOf("2ndof March", "2nd ofMarch", "2nd of March at 5")) {
            assertTrue(details(text).isEmpty(), text)
        }
        assertEquals(LocalDate(2026, 12, 7), details("1st Monday of next month").single().match.targetDate.date)
    }

    @Test fun anIncompleteYearCannotSilentlyUseTheReferenceYear() {
        for (tail in listOf("-2027", "−2027 at 17:00", "+2027 at 5pm", "27 at 5pm", "27.")) {
            assertTrue(details("Call 2nd of March $tail").isEmpty(), tail)
        }
        assertEquals("Ship 3 boxes", details("Ship 2nd of March 3 boxes").single().match.remainingText)
        for (clock in listOf("5 pm", "17:00", "17.00")) {
            assertEquals(
                LocalDateTime(2026, 3, 2, 17, 0),
                details("Call 2nd of March $clock").single().match.targetDate,
                clock
            )
        }
    }

    @Test fun aSeparateYearFirstDateKeepsItsYear() {
        val expected = listOf(LocalDate(2026, 3, 2), LocalDate(2027, 4, 13))
        for (next in listOf("2027-04-13", "2027/04/13")) {
            val text = "2nd of March, $next"
            val matches = parser.parseDetailed(text, DateOrder.YMD, reference, TimeZone.UTC)
            assertEquals(expected, matches.map { it.match.targetDate.date }.sorted(), text)
            assertEquals(parser.parse(text, DateOrder.YMD, reference, TimeZone.UTC), matches.map { it.match }, text)
            if ('-' in next) assertEquals(expected, details(text).map { it.match.targetDate.date }.sorted())
        }
    }

    @Test fun leapDayInheritsTheStartYearOfARange() {
        val match = details("from 28th of February 2028 to 29th of February").single().match
        assertEquals(LocalDate(2028, 2, 28), match.targetDate.date)
        assertEquals(LocalDate(2028, 2, 29), match.endDate?.date)
    }
}
