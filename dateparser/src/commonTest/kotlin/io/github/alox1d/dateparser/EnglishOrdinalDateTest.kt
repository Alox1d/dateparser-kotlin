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
