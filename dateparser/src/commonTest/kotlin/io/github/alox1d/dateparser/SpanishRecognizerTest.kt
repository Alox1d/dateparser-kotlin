package io.github.alox1d.dateparser

import kotlin.test.*
import kotlin.time.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone

class SpanishRecognizerTest {
    private val parser = DateParser()
    private val reference = Instant.parse("2026-12-16T11:15:00Z")
    private val zone = TimeZone.of("America/Argentina/Buenos_Aires")

    @Test fun spanishSelectionCapturesTheWholeReminder() {
        val text = "sacar basura mañana a las 09:00"
        val result = parser.parseSpanishDetailed(text, reference, zone).single()
        assertEquals("sacar basura", result.match.remainingText)
        assertEquals(listOf(13..30), result.matchedRanges)
        assertEquals("mañana a las 09:00", text.substring(result.matchedRanges.single()))
        assertTrue(result.hasExplicitDate)
        assertTrue(result.hasExplicitTime)
        assertEquals(Instant.parse("2026-12-17T12:00:00Z"), result.match.instant)

        // Without explicit selection the existing grammar still sees only the clock.
        val default = parser.parseDetailed(text, reference, zone).single()
        assertEquals("09:00", text.substring(default.matchedRanges.single()))
        assertFalse(default.hasExplicitDate)
    }

    @Test fun dayAndClockPhrasesUseTheOriginalUtf16Range() {
        checkPair("mañana a las 9", "tomorrow at 9am", "2026-12-17T12:00:00Z", true, true)
        checkPair("MAÑANA\u00a0a las 08:15", "tomorrow at 08:15am", "2026-12-17T11:15:00Z", true, true)
        checkPair("pasado mañana", "in 2 days", "2026-12-18T11:15:00Z", true, false)
    }

    @Test fun calendarDaysAndElapsedHoursDivergeAcrossSpringForward() {
        val start = Instant.parse("2024-03-09T17:00:00Z")
        val newYork = TimeZone.of("America/New_York")
        val day = checkPair("mañana", "tomorrow", "2024-03-10T16:00:00Z", true, false, start, newYork)
        val hours = checkPair("en 24 horas", "in 24 hours", "2024-03-10T17:00:00Z", false, true, start, newYork)
        assertEquals(LocalDateTime(2024, 3, 10, 12, 0), day.match.targetDate)
        assertEquals(LocalDateTime(2024, 3, 10, 13, 0), hours.match.targetDate)
    }

    @Test fun morningPrefixesMustBeWholeWords() {
        for (title in listOf("Preparar la fiesta", "Revisar la factura duplicada")) {
            val text = "$title mañana a las 09:00"
            val result = parser.parseSpanishDetailed(text, reference, zone).single()
            assertEquals(title, result.match.remainingText)
            assertEquals("mañana a las 09:00", text.substring(result.matchedRanges.single()))
            assertEquals(Instant.parse("2026-12-17T12:00:00Z"), result.match.instant)
        }
    }

    @Test fun pasadoMananaKeepsEstaInTheTitle() {
        fun checkReminder(text: String, range: IntRange, expected: String) {
            val result = parser.parseSpanishDetailed(text, reference, zone).single()
            assertEquals("Comprar esta", result.match.remainingText)
            assertEquals(listOf(range), result.matchedRanges)
            assertEquals(Instant.parse(expected), result.match.instant)
        }

        checkReminder("Comprar esta pasado mañana", 13..25, "2026-12-18T11:15:00Z")
        checkReminder("Comprar esta pasado mañana a las 09:00", 13..37, "2026-12-18T12:00:00Z")
    }

    @Test fun ambiguousOrIncompletePhrasesNeverYieldAPartialMatch() {
        for (text in listOf(
            "por la mañana", "Leer el informe de mañana", "por la mañana a las 09:00",
            "por la pasado mañana", "Leer el informe de pasado mañana",
            "Llamar esta mañana a las 09:00", "Pasear cada mañana",
            "mañanas", "09:00", "mañana a las", "mañana a las 24:00",
            "mañana a las 09:60", "mañana a las 9:5", "pasado mañana a las 09:00:30"
        )) assertTrue(parser.parseSpanishDetailed(text, reference, zone).isEmpty(), text)
    }

    private fun checkPair(
        spanish: String, english: String, expected: String, date: Boolean, time: Boolean,
        start: Instant = reference, timeZone: TimeZone = zone
    ): DetailedDateMatch {
        val title = "📅 Plan"
        val es = parser.parseSpanishDetailed("$title $spanish", start, timeZone).single()
        val en = parser.parseDetailed("$title $english", start, timeZone).single()
        for ((phrase, result) in listOf(spanish to es, english to en)) {
            assertEquals(Instant.parse(expected), result.match.instant, phrase)
            assertEquals(title, result.match.remainingText, phrase)
            assertEquals(listOf((title.length + 1)..(title.length + phrase.length)), result.matchedRanges, phrase)
            assertEquals(date, result.hasExplicitDate, phrase)
            assertEquals(time, result.hasExplicitTime, phrase)
        }
        return es
    }
}
