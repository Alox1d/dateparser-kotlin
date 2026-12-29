package io.github.alox1d.dateparser.internal

import io.github.alox1d.dateparser.DateOrder
import kotlinx.datetime.LocalDate
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.DateTimeUnit
import kotlinx.datetime.plus
import kotlinx.datetime.number

/** Translate recognized English forms into the shared rule grammar, retaining surrounding text. */
internal object EnglishGrammar {
    const val REJECTED = "zzunresolvedtemporalexpressionzz"
    private val ignoreCase = RegexOption.IGNORE_CASE
    private val monthNames = listOf(
        listOf("january", "jan"), listOf("february", "feb"), listOf("march", "mar"),
        listOf("april", "apr"), listOf("may"), listOf("june", "jun"), listOf("july", "jul"),
        listOf("august", "aug"), listOf("september", "sept", "sep"), listOf("october", "oct"),
        listOf("november", "nov"), listOf("december", "dec")
    )
    private val months = monthNames.flatten().sortedByDescending { it.length }.joinToString("|")
    private val start = "(?<![\\p{L}\\d])"
    private val end = "(?![\\p{L}\\d])"
    private val weekdayNames = "monday|tuesday|wednesday|thursday|friday|saturday|sunday"
    private val namedPrefix = "(?:(?:on\\s+)?($weekdayNames)\\s*,?\\s*)?"
    // A rewritten "2nd of March" becomes "2.03". In "Call May 2.03" May is part of the title.
    private val normalizedDate = "(?:0?[1-9]|[12][0-9]|3[01])\\.(?:0[1-9]|1[0-2])(?:\\.\\d{4})?"
    private const val ordinalSuffix = "st|nd|rd|th"
    private const val ordinalArticle = "(?:the\\s+(?=\\d+(?:$ordinalSuffix)\\s+of\\s))?"
    private const val dayBeforeMonth = "([+−-]?\\d+)(?:($ordinalSuffix)(?:\\s+(of)(?=\\s))?)?\\s*"
    // Keep the year prefix of a separate ISO or YMD slash date.
    private const val namedYear = "(?:\\s*,?\\s*(\\d{4,})(?![-/]\\d))?"
    private val monthFirst = Regex(
        "$start$namedPrefix($months)\\.?\\s*(?!$normalizedDate$end|\\d+[/:]\\d|\\d{4,}-\\d+-\\d)" +
            "([+-]?\\d+)($ordinalSuffix)?$namedYear$end",
        ignoreCase
    )
    private val dayFirst = Regex(
        "$start$namedPrefix$ordinalArticle$dayBeforeMonth($months)\\.?$namedYear$end", ignoreCase
    )
    // A year-like token before "at" or the end must not turn into a date in the reference year.
    private val incompleteOrdinalYear = Regex(
        "\\s+(?:[+−-]\\d+|\\d{1,3})(?=\\s+at\\b|\\s*[.!?]?\\s*$)", ignoreCase
    )
    private val invalidCommaNamedYear = Regex(
        "$start(?:(?:$months)\\.?\\s*[+-]?\\d+(?:$ordinalSuffix)?|" +
            "$dayBeforeMonth(?:$months)\\.?)\\s*,\\s*(?:[+−-]\\d+|\\d{1,3})" +
            "(?!\\s*(?:[/:-]|\\.\\d|[ap]\\.?m\\.?$end))$end",
        ignoreCase
    )
    private val slashDate = Regex("$start(\\d{1,6})/(\\d{1,3})(?:/(\\d{1,6}))?$end")
    private val isoDate = Regex("$start(\\d{4,})-(\\d{1,3})-(\\d{1,3})$end")
    private val numericCandidate = Regex("$start[+-]?\\d+(?:[/:-]\\d+)+$end")
    private val meridiem = "[ap]\\.?m\\.?$end"
    private val spacedMeridiem = Regex("\\s+$meridiem", ignoreCase)
    private val amPmCandidate = Regex("$start[+−-]?\\d+(?::\\d*)*\\s*$meridiem", ignoreCase)
    private val amPm = Regex("$start(\\d{1,3})(?::(\\d{1,3}))?(?::(\\d{1,3}))?\\s*([ap])\\.?m\\.?$end", ignoreCase)
    // Validate complete numeric colon clocks next to recognized date/time cues.
    // The legacy 24:30 rollover remains supported.
    private val colonClockCandidate = "[+−-]?\\d+(?::\\d*)+"
    private val clockTokenEnd = "(?![\\p{L}\\d:])"
    private val relativeDay = "(?:\\b(?:today|tomorrow|tomorow|yesterday)|${start}(?:завтра|послезавтра))"
    private val clockAfterCue = Regex(
        "(?:\\bat|${start}в|$relativeDay)\\s+(?:\\(\\s*)?" +
            "($colonClockCandidate)$clockTokenEnd(?:\\s+([ap]\\.?m\\.?)$end)?",
        ignoreCase
    )
    private val standaloneClockShape = Regex("[0-9]{1,2}:[0-9]{2}(?::[0-9]{1,2})?")
    private val russianWeekday = "(?:в|во)\\s+(?:понедельник|вторник|среду|четверг|пятницу|субботу|воскресенье)"
    private val calendarDay = "(?:$normalizedDate|(?:(?:on|next)\\s+)?(?:$weekdayNames)|$russianWeekday)"
    private val clockAfterCalendarDate = Regex(
        "$start(?<!\\.)$calendarDay\\s+(?:\\(\\s*)?($colonClockCandidate)$clockTokenEnd",
        ignoreCase
    )
    // Capture one clock per endpoint, or an empty group for a date without a clock.
    // Require both endpoints so a title such as "from −03:00 to Berlin" is left alone.
    private val rangeDay = "(?:$calendarDay|$relativeDay)"
    private val rangeClock = "(?:(?:at|в)\\s+)?(?:\\(\\s*)?($colonClockCandidate)$clockTokenEnd(?:\\s*\\))?"
    private val rangeEndpoint = "(?:(?:$rangeDay\\s+)?$rangeClock|$rangeDay$end)"
    private val colonClockRange = Regex(
        "$start(?:from|с)\\s+$rangeEndpoint\\s+(?:to|until|до)\\s+$rangeEndpoint",
        ignoreCase
    )
    private val nextPeriod = Regex("\\bnext\\s+(week|month|year)s?\\b", ignoreCase)
    private val dottedDate = Regex("$start(?<!\\d\\.)([+-]?\\d{1,2})\\.(\\d{2})\\.(\\d{1,4})(?!\\.\\d)$end")
    private val weekday = Regex("\\b(?:(on|next|every)\\s+)?(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b", ignoreCase)
    private val firstWeekdayNextMonth = Regex(
        "$start(?:(every|each)\\s+)?(?:the\\s+)?(first|second|third|fourth|fifth|last|\\d+(?:st|nd|rd|th))\\s+($weekdayNames)\\s+of\\s+next\\s+month$end",
        ignoreCase
    )
    private val ambiguousSecondRecurrence = Regex(
        "${start}every\\s+second\\s+(?:minute|hour|day|week|month|year)$end",
        ignoreCase
    )
    private val unit = "(?:years?|months?|weeks?|days?|hours?|minutes?|seconds?)"
    private val periodCount = "[+−-]?\\d+"
    private val compoundCount = Regex(periodCount)
    private val compound = Regex("\\b(?:in|after|every)\\s+$periodCount\\s+$unit(?:\\s+and\\s+$periodCount\\s+$unit)+\\b", ignoreCase)
    private val compoundJoin = Regex("\\s+and\\s+|\\+\\d+", ignoreCase)

    private val fractionalCount = "[+−-]?\\d*[.,]\\d+"
    private val russianPeriodUnit = "(?:секунд[ауые]?|минут[ауые]?|час(?:а|ов)?|день|дня|дней|" +
        "недел[яиюь]|месяц(?:а|ев)?|год(?:а|ов)?|лет)"
    private val fractionalEnglishPeriod = fractionalPeriod("(?:in|after|every)", unit, "and")
    private val fractionalRussianPeriod = fractionalPeriod("(?:через|кажд(?:ый|ые|ая|ую|ое))", russianPeriodUnit, "и")

    private fun fractionalPeriod(cue: String, units: String, conjunction: String): Regex {
        return Regex(
            "$start$cue\\s+(?:(?:$periodCount|\\(\\s*$periodCount\\s*\\))\\s+$units\\s+(?:$conjunction\\s+)?)*" +
                "(?:$fractionalCount|\\(\\s*$fractionalCount\\s*\\))\\s+$units$end",
            ignoreCase
        )
    }

    private val russianRangeWeekdays = mapOf(
        "понедельника" to "понедельник", "вторника" to "вторник", "среды" to "среда",
        "четверга" to "четверг", "пятницы" to "пятница", "субботы" to "суббота",
        "воскресенья" to "воскресенье"
    )
    private val russianRangeWeekday = russianRangeWeekdays.keys.joinToString("|")
    private val russianRangeWeekdayToken = Regex("$start(?:$russianRangeWeekday)$end", ignoreCase)
    private val russianRangeClock = "(?:в\\s+)?(?:\\(\\s*)?$colonClockCandidate$clockTokenEnd(?:\\s*\\))?"
    private val russianRangeClockToken = Regex("$start$colonClockCandidate$clockTokenEnd")
    private val russianRangeEndpoint =
        "(?:(?:$russianRangeWeekday|$normalizedDate)(?:\\s+$russianRangeClock)?|$russianRangeClock)"
    private val russianWeekdayRange = Regex(
        "${start}с\\s+$russianRangeEndpoint\\s+до\\s+$russianRangeEndpoint$end", ignoreCase
    )

    private val rangeOpening = Regex("(?<!\\S)\\(?(?:from|с)\\s+", ignoreCase)
    private val rangeLink = Regex("\\s+(?:to|until|до)\\s+", ignoreCase)
    private val rangeDivider = Regex("${rangeLink.pattern}$", ignoreCase)

    // Check clock shapes before the AM/PM rewrite, including e.g. "(8 pm)" and "17.30".
    private val otherClock = "(?:${amPm.pattern}|(?:[01]?\\d|2[0-4])\\.[0-5]\\d(?!\\.\\d)$end)"
    private val endpointForms = listOf(
        monthFirst, isoDate, slashDate, Regex(rangeEndpoint, ignoreCase),
        Regex("(?:(?:at|в)\\s+)?(?:\\(\\s*$otherClock\\s*\\)|$otherClock)", ignoreCase)
    )

    // "From Sam to May" can be a title. Require a date or time on the other side of the divider.
    private fun isRangeEndpoint(text: String, start: Int, after: Int): Boolean {
        val left = rangeStart(text, start)
        if (left != null && endpointForms.any { it.matchesAt(left, 0) }) return true
        val link = rangeLink.matchAt(text, after) ?: return false
        val opening = rangeOpening.findAll(text.substring(0, start)).lastOrNull() ?: return false
        return opening.range.last + 1 == start && endpointForms.any { it.matchesAt(text, link.range.last + 1) }
    }

    private fun rangeStart(text: String, dateStart: Int): String? {
        val prefix = text.substring(0, dateStart)
        val divider = rangeDivider.find(prefix) ?: return null
        val beforeDivider = prefix.substring(0, divider.range.first)
        val opening = rangeOpening.findAll(beforeDivider).lastOrNull() ?: return null
        return beforeDivider.substring(opening.range.last + 1).trim()
    }

    fun normalize(
        text: String, dateOrder: DateOrder?, referenceDate: LocalDate = LocalDate(2000, 1, 1),
        source: MatchSource? = null, resolveStartYear: (String) -> Int? = { null }
    ): String {
        // A comma-marked signed or abbreviated year cannot fall back to the reference year.
        if (invalidCommaNamedYear.containsMatchIn(text)) return REJECTED
        // A fractional amount can otherwise be split into a clock and a partial period.
        if (fractionalEnglishPeriod.containsMatchIn(text) || fractionalRussianPeriod.containsMatchIn(text)) return REJECTED
        // "Every second day" uses an ordinal, so do not parse it as one second plus one day.
        if (ambiguousSecondRecurrence.containsMatchIn(text)) return REJECTED
        // An unresolved bare hour must not silently inherit the reference clock.
        // Only explicit AM/PM or minutes disambiguate these otherwise partial matches.
        val ambiguousAtHour = Regex("\\bat\\s+\\d{1,3}\\b(?!\\s*(?:[:.]\\d|[ap]\\.?m\\.?))", ignoreCase)
        // Match the number after the calendar word regardless of the next character.
        // Unicode symbol categories differ between JVM and Kotlin/Native for emoji.
        val trailingDateHour = Regex(
            "\\b(?:today|tomorrow|tomorow|yesterday)\\s+\\d{1,3}\\b(?!\\s*(?:[:.]\\d|[ap]\\.?m\\.?))",
            ignoreCase
        )
        if (ambiguousAtHour.containsMatchIn(text) || trailingDateHour.containsMatchIn(text)) return REJECTED
        // An invalid clock must not leave behind an otherwise valid date-only match.
        // Validate the whole token: a prefix like 19:30 from 19:30:15:0 is misleading.
        for (match in clockAfterCue.findAll(text)) {
            val (clock, amPmSuffix) = match.destructured
            val valid = if (amPmSuffix.isEmpty()) isSupportedColonClock(clock) else isValidColonClock(clock)
            if (!valid) return REJECTED
        }
        val referenceYear = referenceDate.year
        var rejected = false
        fun date(
            dayText: String, month: Int, yearText: String = "", ordinal: String = "", namedWeekday: String = "",
            source: String? = null, dateStart: Int = 0
        ): String {
            val day = dayText.toIntOrNull()
            val year = when {
                yearText.isNotEmpty() -> yearText.toIntOrNull()
                source != null -> rangeStart(source, dateStart)?.let(resolveStartYear) ?: referenceYear
                else -> referenceYear
            }
            val suffix = when {
                day == null -> ""
                day % 100 in 11..13 -> "th"
                day % 10 == 1 -> "st"
                day % 10 == 2 -> "nd"
                day % 10 == 3 -> "rd"
                else -> "th"
            }
            if (dayText.startsWith("-") || dayText.startsWith("+") || day == null || year == null || year !in 1..9999 ||
                (ordinal.isNotEmpty() && ordinal.lowercase() != suffix)) {
                rejected = true
                return REJECTED
            }
            val localDate = runCatching { LocalDate(year, month, day) }.getOrNull()
            if (localDate == null ||
                namedWeekday.isNotEmpty() && localDate.dayOfWeek != DayOfWeek.valueOf(namedWeekday.uppercase())) {
                rejected = true
                return REJECTED
            }
            val result = "$day.${month.toString().padStart(2, '0')}"
            return " " + (if (yearText.isEmpty()) result else "$result.${year.toString().padStart(4, '0')}") + " "
        }
        fun month(name: String) = monthNames.indexOfFirst { name.lowercase() in it } + 1
        for (candidate in numericCandidate.findAll(text)) {
            if ('/' in candidate.value && !slashDate.matches(candidate.value) ||
                '-' in candidate.value && candidate.value.count { it == '-' } >= 2 && !isoDate.matches(candidate.value)) {
                return REJECTED
            }
        }
        for (candidate in amPmCandidate.findAll(text)) {
            if (!amPm.matches(candidate.value)) return REJECTED
        }
        for (candidate in dottedDate.findAll(text)) {
            // An abbreviated explicit year would otherwise be normalized to an ancient AD year.
            if (candidate.groupValues[3].length != 4) return REJECTED
            date(candidate.groupValues[1], candidate.groupValues[2].toIntOrNull() ?: 0, candidate.groupValues[3])
        }
        for (candidate in compound.findAll(text)) {
            if (compoundCount.findAll(candidate.value).any { (it.value.toIntOrNull() ?: 0) <= 0 }) return REJECTED
        }
        if (rejected) return REJECTED
        var result = dayFirst.rewrite(text, source?.newPass()) { m ->
            val (weekday, day, suffix, of, name, year) = m.destructured
            val after = m.range.last + 1
            if (year.length > 4 || spacedMeridiem.matchesAt(text, after) ||
                (of.isNotEmpty() && year.isEmpty() && incompleteOrdinalYear.matchesAt(text, after))) {
                rejected = true
                REJECTED
            } else date(day, month(name), year, suffix, weekday, text, m.range.first)
        }
        // A title such as "Call May 1st Monday ..." must not turn "May 1st" into a named date.
        val ordinalRanges = firstWeekdayNextMonth.findAll(result).map { it.range }.toList()
        result = monthFirst.rewrite(result, source?.newPass()) { m ->
            val (weekday, name, day, suffix, year) = m.destructured
            if (ordinalRanges.any { it.first <= m.range.last && m.range.first <= it.last }) return@rewrite m.value
            // Leave "Call May 7 pm" for the clock pass. Rewriting it as "7.05 pm" would read 05 as the hour.
            val marker = spacedMeridiem.matchAt(result, m.range.last + 1)
            if (marker != null && weekday.isEmpty() && suffix.isEmpty() && year.isEmpty() &&
                amPm.matchesAt(result, m.range.last + 1 - day.length) &&
                !isRangeEndpoint(result, m.range.first, marker.range.last + 1)) {
                return@rewrite m.value
            }
            // A weekday or a range binds the day to the month. A trailing AM/PM then has no hour.
            if (marker != null || year.length > 4) {
                rejected = true
                REJECTED
            } else date(day, month(name), year, suffix, weekday, result, m.range.first)
        }
        result = firstWeekdayNextMonth.rewrite(result, source?.newPass()) { m ->
            val monthStart = runCatching {
                LocalDate(referenceDate.year, referenceDate.month.number, 1).plus(1, DateTimeUnit.MONTH)
            }.getOrNull()
            if (m.groupValues[1].isNotEmpty() || m.groupValues[2].lowercase() !in listOf("first", "1st") || monthStart == null) {
                rejected = true
                REJECTED
            } else {
                val dayOfWeek = DayOfWeek.valueOf(m.groupValues[3].uppercase())
                val offset = (dayOfWeek.ordinal - monthStart.dayOfWeek.ordinal + 7) % 7
                val resolved = monthStart.plus(offset, DateTimeUnit.DAY)
                date(resolved.day.toString(), resolved.month.number, resolved.year.toString())
            }
        }
        if (rejected) return REJECTED
        result = isoDate.rewrite(result, source?.newPass()) { m -> date(m.groupValues[3], m.groupValues[2].toInt(), m.groupValues[1]) }
        result = slashDate.rewrite(result, source?.newPass()) { m ->
            val first = m.groupValues[1].toInt()
            val second = m.groupValues[2].toInt()
            val third = m.groupValues[3]
            val order = dateOrder ?: when {
                first in 13..31 && second in 1..12 -> DateOrder.DMY
                second in 13..31 && first in 1..12 -> DateOrder.MDY
                first == second && first in 1..12 -> DateOrder.DMY
                else -> null
            }
            // An abbreviated year such as 26 must not silently become AD 26.
            val explicitYear = if (order == DateOrder.YMD) m.groupValues[1] else third
            if (explicitYear.isNotEmpty() && explicitYear.length != 4) {
                rejected = true
                REJECTED
            } else when (order) {
                DateOrder.DMY -> date(m.groupValues[1], second, third, source = result, dateStart = m.range.first)
                DateOrder.MDY -> date(m.groupValues[2], first, third, source = result, dateStart = m.range.first)
                DateOrder.YMD -> if (third.isEmpty()) { rejected = true; REJECTED } else date(third, second, m.groupValues[1])
                null -> { rejected = true; REJECTED }
            }
        }
        result = amPm.rewrite(result, source?.newPass()) { m ->
            val hour = m.groupValues[1].toIntOrNull()
            val minute = m.groupValues[2].ifEmpty { "0" }.toInt()
            val second = m.groupValues[3].ifEmpty { "0" }.toInt()
            if (hour == null || hour !in 1..12 || minute !in 0..59 || second !in 0..59) {
                rejected = true
                REJECTED
            } else {
                val hours = hour % 12 + if (m.groupValues[4].equals("p", true)) 12 else 0
                " " + listOf(hours, minute, second).joinToString(":") { it.toString().padStart(2, '0') } + " "
            }
        }
        if (rejected) return REJECTED
        // AM/PM normalization also makes mixed-format ranges comparable.
        for (range in colonClockRange.findAll(result)) {
            val (from, to) = range.destructured
            if ((from.isNotEmpty() && !isSupportedColonClock(from)) ||
                (to.isNotEmpty() && !isSupportedColonClock(to))
            ) return REJECTED
        }
        if (clockAfterCalendarDate.findAll(result).any { !isSupportedColonClock(it.groupValues[1]) }) return REJECTED
        result = nextPeriod.rewrite(result, source?.newPass()) { "in 1 ${it.groupValues[1].lowercase()}" }
        result = weekday.rewrite(result, source?.newPass()) { if (it.groupValues[1].isEmpty()) "on ${it.value}" else it.value }
        if (result.contains("до", ignoreCase = true)) {
            val weekdays = source?.newPass()
            result = russianWeekdayRange.replace(result) { range ->
                val normalized = russianRangeWeekdayToken.rewrite(range.value, weekdays, range.range.first) { endpoint ->
                    "в " + russianRangeWeekdays.getValue(endpoint.value.lowercase())
                }
                if (normalized != range.value &&
                    russianRangeClockToken.findAll(range.value).any { !isSupportedColonClock(it.value) }
                ) rejected = true
                normalized
            }
        }
        if (rejected) return REJECTED
        val joins = source?.newPass()
        return compound.replace(result) { phrase ->
            compoundJoin.rewrite(phrase.value, joins, phrase.range.first) {
                if (it.value.startsWith('+')) it.value.drop(1) else " "
            }
        }
    }

    private fun isSupportedColonClock(value: String): Boolean =
        standaloneClockShape.matches(value) && isValidColonClock(value)

    private fun isValidColonClock(value: String): Boolean {
        if (value.startsWith('+') || value.startsWith('-') || value.startsWith('−')) return false
        val parts = value.split(':')
        if (parts.size !in 2..3 || parts[0].length > 3 || parts[1].length !in 1..2 ||
            (parts.size == 3 && parts[2].length !in 1..2)) return false
        val hour = parts[0].toIntOrNull() ?: return false
        val minute = parts[1].toIntOrNull() ?: return false
        val second = parts.getOrNull(2)?.toIntOrNull() ?: 0
        return hour in 0..24 && minute in 0..59 && second in 0..59
    }
}
