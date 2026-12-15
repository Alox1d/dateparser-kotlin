package io.github.alox1d.dateparser

import kotlin.test.*
import kotlin.time.Instant
import kotlinx.datetime.TimeZone

class FeedbackRegressionTest {
    private val parser = DateParser()
    private val reference = Instant.parse("2026-10-15T10:15:00Z")

    @Test fun unconsumedBareClockDoesNotSilentlyScheduleReferenceHour() {
        for (input in listOf("Remind me tomorow at 7", "Buy milk tomorrow at 7", "🛒 Buy milk tomorrow at 7 🥛")) {
            assertTrue(parser.parse(input, reference, TimeZone.UTC).isEmpty(), input)
        }
    }

    @Test fun explicitAmPmAndTwentyFourHourClocksRemainSupported() {
        for (input in listOf("Buy milk tomorrow 7pm", "Buy milk tomorrow at 7pm", "Buy milk tomorrow at 19:00")) {
            assertEquals(Instant.parse("2026-10-16T19:00:00Z"), parser.parse(input, reference, TimeZone.UTC).single().instant, input)
        }
    }

    @Test fun unresolvedHoursAreRejectedAcrossCalendarForms() {
        for (input in listOf(
            "Pay on 2026-10-18 at 7", "Pay after 2 days at 7", "Завтра at 7",
            "Buy milk tomorrow 7", "Buy milk today 7"
        )) {
            assertTrue(parser.parse(input, reference, TimeZone.UTC).isEmpty(), input)
        }
        assertEquals("Buy 7 apples", parser.parse("Buy 7 apples tomorrow", reference, TimeZone.UTC).single().remainingText)
        assertEquals(Instant.parse("2026-10-16T19:00:00Z"),
            parser.parse("Buy milk tomorrow at 7 pm", reference, TimeZone.UTC).single().instant)
    }

    @Test fun invalidOrTrailingBareHoursMustNotFallBackToReferenceClock() {
        for (input in listOf(
            "Buy milk tomorrow at 25", "Buy milk tomorrow 25",
            "Buy milk tomorrow 7, please", "🛒 Buy milk tomorrow 7 🥛"
        )) {
            assertTrue(parser.parse(input, reference, TimeZone.UTC).isEmpty(), input)
        }
    }

    @Test fun invalidExplicitColonClocksCannotLeavePartialDateMatches() {
        for (input in listOf(
            "Buy milk tomorrow at 25:00",
            "Buy milk tomorrow at 25:99",
            "Buy milk tomorrow at 19:61",
            "Buy milk tomorrow at 19:30:60",
            "Buy milk tomorrow 25:00",
            "Pay on 2026-10-18 at 25:00"
        )) {
            assertTrue(parser.parse(input, reference, TimeZone.UTC).isEmpty(), input)
        }
        assertEquals(
            Instant.parse("2026-10-16T19:00:00Z"),
            parser.parse("Buy milk tomorrow at 19:00", reference, TimeZone.UTC).single().instant
        )
    }

    @Test fun malformedColonClockTokensCannotProducePartialDateMatches() {
        for (input in listOf(
            "Buy milk tomorrow at 19:300",
            "Buy milk tomorrow at 9999:30",
            "Buy milk tomorrow at 19:30:15:0",
            "Buy milk tomorrow at 19:30:",
            "Buy milk tomorrow 19:30:15:0",
            "Pay on 2026-10-18 at 19:300"
        )) {
            assertTrue(parser.parse(input, reference, TimeZone.UTC).isEmpty(), input)
        }
        for (input in listOf("Buy milk tomorrow at 19:30", "Buy milk tomorrow at 19:30:15",
            "Buy milk tomorrow at 24:30")) {
            assertEquals(1, parser.parse(input, reference, TimeZone.UTC).size, input)
        }
    }

    @Test fun invalidClockAfterAtCannotHideBehindASignOrParentheses() {
        for (text in listOf(
            "Pay tomorrow at (25:00)",
            "Pay tomorrow at +19:00",
            "Pay tomorrow at -19:00",
            "Pay tomorrow at (+19:00)",
            "Pay tomorrow at −19:00",
            "Pay tomorrow at (−19:00)",
            "Pay tomorrow at −7:30pm",
            "Pay tomorrow at −7pm"
        )) {
            assertTrue(parser.parse(text, reference, TimeZone.UTC).isEmpty(), text)
        }
    }

    @Test fun validClockAfterAtCanBeParenthesized() {
        val match = parser.parse("Pay tomorrow at (19:00)", reference, TimeZone.UTC).single()
        assertEquals(Instant.parse("2026-10-16T19:00:00Z"), match.instant)
    }

    @Test fun invalidExplicitRussianClocksCannotLeaveDateOnlyMatches() {
        for (text in listOf(
            "встреча завтра в 25:00",
            "встреча завтра в 19:61",
            "встреча завтра в (25:00)",
            "встреча завтра в +19:00",
            "ВСТРЕЧА ЗАВТРА В 25:00",
            "Встреча завтра в −19:00"
        )) {
            assertTrue(parser.parse(text, reference, TimeZone.UTC).isEmpty(), text)
        }
    }

    @Test fun validExplicitRussianClocksKeepTheirTime() {
        for ((text, expected) in listOf(
            "встреча завтра в (19:00)" to "2026-10-16T19:00:00Z",
            "встреча завтра в 19:30:59" to "2026-10-16T19:30:59Z",
            "встреча завтра в 24:30" to "2026-10-17T00:30:00Z"
        )) {
            assertEquals(Instant.parse(expected), parser.parse(text, reference, TimeZone.UTC).single().instant, text)
        }
    }

    @Test fun partialPlainClockFieldsCannotFallBackToTheReferenceClock() {
        for (text in listOf(
            "Pay tomorrow at 19:6",
            "Pay tomorrow at 019:30",
            "Pay tomorrow at (19:6)",
            "Pay tomorrow 19:6",
            "Встреча завтра в 19:6"
        )) {
            assertTrue(parser.parse(text, reference, TimeZone.UTC).isEmpty(), text)
        }
    }

    @Test fun supportedShortAmPmAndSecondsStillResolve() {
        for ((text, expected) in listOf(
            "Pay tomorrow at 7:3 pm" to "2026-10-16T19:03:00Z",
            "Pay tomorrow at 7:3pm" to "2026-10-16T19:03:00Z",
            "Pay tomorrow at (7:3 pm)" to "2026-10-16T19:03:00Z",
            "Pay tomorrow at 19:30:6" to "2026-10-16T19:30:06Z"
        )) {
            assertEquals(Instant.parse(expected), parser.parse(text, reference, TimeZone.UTC).single().instant, text)
        }
    }

    @Test fun invalidClocksAdjacentToCalendarDatesCannotLeaveDateOnlyMatches() {
        for (text in listOf(
            "Pay March 12 25:00",
            "Pay 12 March 19:61",
            "Meet Friday 25:00",
            "Meet 2026-03-12 25:00",
            "Pay 13/04/2026 19:61",
            "Встретиться 29.02.2024 19:61",
            "Pay tomorrow +19:00",
            "Pay tomorrow (−19:00)",
            "Pay tomorrow (25:00)",
            "Pay March 12 −19:00",
            "Meet Friday (+19:00)",
            "Pay 2026-03-12 -19:00",
            "Встретиться 29.02.2024 −19:00"
        )) {
            assertTrue(parser.parse(text, reference, TimeZone.UTC).isEmpty(), text)
        }
    }

    @Test fun invalidSignedRangeClocksCannotLeaveOneEndpoint() {
        for (text in listOf(
            "from −17:00 to 18:00",
            "from 17:00 until (−18:00)",
            "с −17:00 до 18:00"
        )) {
            assertTrue(parser.parse(text, reference, TimeZone.UTC).isEmpty(), text)
        }
    }

    @Test fun invalidClocksCannotLeaveOnlyARussianCalendarDay() {
        for (text in listOf(
            "Встреча завтра −19:00",
            "Послезавтра (+08:15)",
            "Встреча в пятницу -19:00",
            "В среду (25:00)"
        )) {
            assertTrue(parser.parse(text, reference, TimeZone.UTC).isEmpty(), text)
        }
    }

    @Test fun invalidClockCannotLeaveOnlyTheDatedEndOfARange() {
        for (text in listOf(
            "from −17:00 to Friday at 18:00",
            "from (25:00) until 2026-10-16 18:00",
            "с +17:00 до 16.10.2026 в 18:00"
        )) {
            assertTrue(parser.parse(text, reference, TimeZone.UTC).isEmpty(), text)
        }
    }

    @Test fun invalidClockCannotLeaveOnlyTheDatedStartOfARange() {
        for (text in listOf(
            "from Friday at 19:00 to −03:00",
            "from March 12 17:00 until +18:00",
            "from next Friday to (25:00)",
            "from tomorrow at 5pm until (−19:00)",
            "Встреча с 13.03.2026 в 17:30 до −19:00"
        )) {
            assertTrue(parser.parse(text, reference, TimeZone.UTC).isEmpty(), text)
        }
    }

    @Test fun aSignedOffsetInTheTitleIsNotARangeBoundary() {
        val text = "Call from −03:00 to Berlin tomorrow at 7pm"
        val match = parser.parse(text, reference, TimeZone.UTC).single()
        assertEquals("Call from −03:00 to Berlin", match.remainingText)
        assertEquals(Instant.parse("2026-10-16T19:00:00Z"), match.instant)
        assertNull(match.endInstant)
    }

    @Test fun validClocksAdjacentToNamedDatesKeepTheExplicitTime() {
        for ((text, expected) in listOf(
            "Pay March 12 19:30" to "2026-03-12T19:30:00Z",
            "Pay 12 March 7:3 pm" to "2026-03-12T19:03:00Z",
            "Pay March 12 24:30" to "2026-03-13T00:30:00Z",
            "Pay March 12 - 19:00" to "2026-03-12T19:00:00Z",
            "Pay tomorrow (19:30)" to "2026-10-16T19:30:00Z",
            "Встреча в пятницу (19:00)" to "2026-10-16T19:00:00Z",
            "Напомни послезавтра 08:15" to "2026-10-17T08:15:00Z"
        )) {
            assertEquals(Instant.parse(expected), parser.parse(text, reference, TimeZone.UTC).single().instant, text)
        }
    }
    @Test fun invalidLeapDayCannotBecomeValidPartialMatch() {
        assertTrue(parser.parse("Pay on February 30, 2026 at 5pm", reference, TimeZone.UTC).isEmpty())
    }
}
