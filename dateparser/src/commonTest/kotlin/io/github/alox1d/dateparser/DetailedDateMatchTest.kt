package io.github.alox1d.dateparser

import kotlin.test.*
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

class DetailedDateMatchTest {
    private val reference = Instant.parse("2026-12-16T11:15:00Z")
    private val zone = TimeZone.of("America/Argentina/Buenos_Aires")
    private val parser = DateParser()

    private fun details(text: String): List<DetailedDateMatch> {
        val results = parser.parseDetailed(text, reference, zone)
        assertEquals(parser.parse(text, reference, zone), results.map { it.match }, text)
        return results
    }

    private fun checkPhrase(text: String, date: Boolean, time: Boolean, vararg phrases: String) {
        val result = details(text).single()
        assertEquals(phrases.toList(), result.matchedRanges.map { text.substring(it) }, text)
        assertEquals(date, result.hasExplicitDate, text)
        assertEquals(time, result.hasExplicitTime, text)
    }

    @Test fun explicitClockCanEqualTheReferenceClock() {
        val date = details("Call Ana tomorrow").single()
        val timed = details("Call Ana tomorrow at 08:15am").single()
        val target = LocalDateTime(2026, 12, 17, 8, 15)
        assertEquals(target, date.match.targetDate)
        assertEquals(target, timed.match.targetDate)
        assertEquals(listOf(9..16), date.matchedRanges)
        assertEquals(listOf(9..27), timed.matchedRanges)
        assertTrue(date.hasExplicitDate)
        assertTrue(timed.hasExplicitDate)
        assertFalse(date.hasExplicitTime)
        assertTrue(timed.hasExplicitTime)
    }

    @Test fun identicalRemaindersStillIdentifyDifferentOccurrences() {
        val matches = details("Call Ana tomorrow tomorrow")
        assertEquals(listOf("Call Ana tomorrow", "Call Ana tomorrow"), matches.map { it.match.remainingText })
        assertEquals(listOf(9..16, 18..25), matches.map { it.matchedRanges.single() }.sortedBy { it.first })
        val repeated = details("Ping 9am 9am")
        assertEquals(listOf(5..7, 9..11), repeated.map { it.matchedRanges.single() }.sortedBy { it.first })
    }

    @Test fun bareClockDoesNotSupplyADateOrRollForward() {
        val result = parser.parseDetailed("trash 9am", Instant.parse("2026-12-16T13:15:00Z"), zone).single()
        assertEquals(LocalDateTime(2026, 12, 16, 9, 0), result.match.targetDate)
        assertFalse(result.hasExplicitDate)
        assertTrue(result.hasExplicitTime)
        assertEquals(listOf(6..8), result.matchedRanges)
    }

    @Test fun offsetsIndexTheUnmodifiedUtf16String() {
        val text = "  📅  Call  Ana\u00a0tomorrow\tat   08:15am!  "
        val range = details(text).single().matchedRanges.single()
        assertEquals(16..36, range)
        assertEquals("tomorrow\tat   08:15am", text.substring(range))
        checkPhrase("🧑‍💻\tВстреча\u202fзавтра  в 08:15.", true, true, "завтра  в 08:15")
    }

    @Test fun separatedPhrasesCanBeRemovedWithoutDeletingTitleWords() {
        val text = "Call tomorrow Ana at 08:15am"
        val ranges = details(text).single().matchedRanges
        assertEquals(listOf(5..12, 18..27), ranges)
        assertEquals("Call  Ana ", ranges.asReversed().fold(text) { title, span -> title.removeRange(span) })
        checkPhrase("Pay 2026-12-31 then at 8am", true, true, "2026-12-31", "at 8am")
        checkPhrase("Call (tomorrow), Ana", true, false, "tomorrow")
        checkPhrase("Pay at 9am.", false, true, "at 9am")
        checkPhrase("Meet Friday at 5 p.m.", true, true, "Friday at 5 p.m.")
    }

    @Test fun sentencePunctuationBetweenRewrittenTokensStaysInTheTitle() {
        checkPhrase("Read at 9am. tomorrow", true, true, "at 9am", "tomorrow")
        checkPhrase("Read at 9 a.m. tomorrow", true, true, "at 9 a.m. tomorrow")
        val text = "Read at 9am, tomorrow"
        assertEquals(listOf("at 9am", "tomorrow"),
            details(text).map { text.substring(it.matchedRanges.single()) })
    }

    @Test fun fuzzyWordsLeaveSurroundingPunctuationAndEmojiInTheTitle() {
        checkPhrase("Title tomorrow: at 9am", true, true, "tomorrow", "at 9am")
        checkPhrase("План завтра…", true, false, "завтра")
        checkPhrase("План «послезавтра»", true, false, "послезавтра")
        checkPhrase("Аренда послезавтра🙂", true, false, "послезавтра")
        checkPhrase("Call #tomorrow", true, false, "tomorrow")
        val quoted = "Call «tomorrow at 9am»"
        assertEquals("Call «»", quoted.removeRange(details(quoted).single().matchedRanges.single()))
        checkPhrase("Pay in +2 days", true, false, "in +2 days")
        checkPhrase("Pay in -1 hour", false, true, "in -1 hour")
        checkPhrase("через −2 дня", true, false, "через −2 дня")
    }

    @Test fun trailingAccentStaysWithItsLetterWhenRemovingThePreview() {
        val text = "План завтра\u0301!"
        val range = details(text).single().matchedRanges.single()
        assertEquals("завтра\u0301", text.substring(range))
        assertEquals("План !", text.removeRange(range))
        checkPhrase("План завтра\u0301 в 9:00", true, true, "завтра\u0301 в 9:00")
        checkPhrase("План послезавтра⭐\uFE0F", true, false, "послезавтра")
    }

    @Test fun ambiguousParticlesStayInTheTitleButDateAndTimeCuesAreHighlighted() {
        val result = details("Turn on tomorrow").single()
        assertEquals("Turn", result.match.remainingText)
        assertEquals(listOf(8..15), result.matchedRanges)
        checkPhrase("Turn (on tomorrow)", true, false, "tomorrow")
        checkPhrase("Look at today", true, false, "today")
        checkPhrase("Turn on 8am", false, true, "8am")
        checkPhrase("Call on Friday", true, false, "on Friday")
        checkPhrase("Call on 31 March", true, false, "on 31 March")
        checkPhrase("Call after tomorrow", true, false, "after tomorrow")
    }

    @Test fun inBeforeARelativeDayBelongsToTheTitle() {
        for ((title, phrase, day) in listOf(
            Triple("Log in", "tomorrow", 17),
            Triple("Check IN", "today", 16),
            Triple("Signed in", "yesterday", 15),
            Triple("Log in", "tomorow", 17),
            Triple("Log in", "завтра", 17),
            Triple("Log in", "послезавтра", 18)
        )) {
            val text = "$title $phrase"
            val result = details(text).single()
            assertEquals(LocalDateTime(2026, 12, day, 8, 15), result.match.targetDate, text)
            assertEquals(title, result.match.remainingText, text)
            assertEquals(listOf((title.length + 1)..text.lastIndex), result.matchedRanges, text)
            assertTrue(result.hasExplicitDate, text)
            assertFalse(result.hasExplicitTime, text)
        }
        val strict = ParseOptions(errorLimit = 0.0)
        assertTrue(parser.parseDetailed("Log in tomorow", reference, zone, strict).isEmpty())
        val threshold = ParseOptions(minimumPrevalence = 70.0)
        assertTrue(parser.parseDetailed("Log in tomorrow", reference, zone, threshold).isEmpty())
    }

    @Test fun checkInPreservesTheClockAndDoesNotStartAPeriod() {
        val text = "🛬 Check in, tomorrow at 9am"
        val result = details(text).single()
        assertEquals(Instant.parse("2026-12-17T12:00:00Z"), result.match.instant)
        assertEquals("🛬 Check in", result.match.remainingText)
        assertEquals("tomorrow at 9am", text.substring(result.matchedRanges.single()))
        assertTrue(result.hasExplicitDate && result.hasExplicitTime)
        // A four-digit number is a duration count only in a period context.
        val reminder = details("Log in tomorrow 1000 days").single()
        assertEquals("Log in 1000 days", reminder.match.remainingText)
        assertEquals(listOf(7..14), reminder.matchedRanges)
    }

    @Test fun actualDelayCuesStillConsumeTheirOwnWords() {
        for (phrase in listOf("after tomorrow", "in 2 days", "через 2 дня")) {
            val text = "Log in $phrase"
            val result = details(text).single()
            assertEquals(LocalDateTime(2026, 12, 18, 8, 15), result.match.targetDate, text)
            assertEquals("Log in", result.match.remainingText, text)
            assertEquals(phrase, text.substring(result.matchedRanges.single()), text)
        }
    }

    @Test fun sourceRangesSurviveCalendarAndClockRewrites() {
        for (phrase in listOf(
            "on the first Monday of next month at 5 pm", "on December 31st, 2026 at 8:15 AM",
            "31st Dec 2026 at 9pm", "2026-12-31 at 9pm", "tomorow at 9pm", "at 09:00 on Friday"
        )) checkPhrase("Plan $phrase", true, true, phrase)
        val text = "Dec 31 2026 and 2027-01-01"
        assertEquals(listOf("Dec 31 2026", "2027-01-01"),
            details(text).map { text.substring(it.matchedRanges.single()) })
    }

    @Test fun optionsDateOrderAndRejectionsApplyToDetailsToo() {
        val input = "Call 03/04/2026 at 5 pm"
        assertTrue(details(input).isEmpty())
        val options = ParseOptions(errorLimit = 0.0)
        for (order in listOf(DateOrder.DMY, DateOrder.MDY)) {
            val result = parser.parseDetailed(input, order, reference, zone, options).single()
            assertEquals(parser.parse(input, order, reference, zone, options).single(), result.match)
            assertEquals("03/04/2026 at 5 pm", input.substring(result.matchedRanges.single()))
        }
        assertTrue(parser.parseDetailed("tomorow", reference, zone, options).isEmpty())
        assertTrue(parser.parseDetailed("tomorrow", reference, zone, ParseOptions(minimumPrevalence = 100.0)).isEmpty())
        for (bad in listOf("", "   ", "Call Ana", "tomorrow at 25:00", "in 0.5 hours")) {
            assertTrue(details(bad).isEmpty(), bad)
        }
    }

    @Test fun onlySuppliedUnitsCountInRelativeExpressions() {
        for (phrase in listOf("next week and 2 days", "in 1 month", "in 0 days", "через 2 дня"))
            checkPhrase(phrase, true, false, phrase)
        for (phrase in listOf("in 2 hours", "in 0 hours", "через полчаса"))
            checkPhrase(phrase, false, true, phrase)
        checkPhrase("in 1 month and 2 hours", true, true, "in 1 month and 2 hours")
        checkPhrase("in 2 days at 08:15am", true, true, "in 2 days at 08:15am")
        val text = "Meet in 1 week and +2 days and Pay in 9 days"
        assertEquals(listOf("in 1 week and +2 days", "in 9 days"),
            details(text).map { text.substring(it.matchedRanges.single()) })
    }

    @Test fun bothEndpointsCountButTheRepeatPeriodAloneDoesNot() {
        checkPhrase("from 9am to 10am", false, true, "from 9am to 10am")
        checkPhrase("from Friday to Monday", true, false, "from Friday to Monday")
        checkPhrase("from Friday to Monday at 9am", true, true, "from Friday to Monday at 9am")
        checkPhrase("с пятницы (17:30) до понедельника (19:30)", true, true,
            "с пятницы", "17:30", "до понедельника", "19:30")
        checkPhrase("every 2 days", false, false, "every 2 days")
        checkPhrase("every Monday at 9am", true, true, "every Monday at 9am")
        checkPhrase("every 2 days at 08:15am", false, true, "every 2 days at 08:15am")
    }
}
