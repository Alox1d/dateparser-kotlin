package io.github.alox1d.dateparser.internal

import kotlinx.datetime.DateTimePeriod

/** A single complete reminder suffix. No standalone clock or date-only retry on bad input. */
internal object SpanishRecognizer {
    private const val boundary = """(?<![\p{L}\p{M}\p{N}_])"""
    private const val space = """[\s\p{Zs}]+"""
    private val day = Regex(
        boundary + "(pasado$space)?mañana" +
            "(?:${space}a${space}las$space([01]?[0-9]|2[0-3])(?::([0-5][0-9]))?)?$",
        RegexOption.IGNORE_CASE
    )
    private val elapsed = Regex("${boundary}en${space}24${space}horas$", RegexOption.IGNORE_CASE)
    private val ambiguousPrefix = Regex("$boundary(?:la|de)$", RegexOption.IGNORE_CASE)
    private val morningPrefix = Regex("$boundary(?:esta|cada)$", RegexOption.IGNORE_CASE)

    fun recognize(text: String): ParsedDate? {
        val input = text.trimEnd()
        val date = day.find(input)
        val phrase = date ?: elapsed.find(input) ?: return null
        val title = input.substring(0, phrase.range.first).trim()

        val fields = TimeList()
        val period = if (date != null) {
            val (pasado, hour, minute) = date.destructured
            if (ambiguousPrefix.containsMatchIn(title)) return null
            if (pasado.isEmpty() && morningPrefix.containsMatchIn(title)) return null
            fields.suppliedDate = true
            fields.suppliedTime = hour.isNotEmpty()
            fields.fixedHours = hour.toIntOrNull()
            fields.fixedMinutes = minute.toIntOrNull()
            DateTimePeriod(days = if (pasado.isEmpty()) 1 else 2)
        } else {
            fields.suppliedTime = true
            DateTimePeriod(hours = 24)
        }
        return ParsedDate(
            target_date = fields, period_time = TimeList(), max_date = TimeList(),
            string = title, confidence = 100, contexts = arrayListOf(),
            relativePeriod = period, matchedRanges = listOf(phrase.range)
        )
    }
}
