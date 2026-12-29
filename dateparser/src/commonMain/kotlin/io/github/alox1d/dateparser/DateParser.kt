package io.github.alox1d.dateparser

import io.github.alox1d.dateparser.internal.*
import kotlin.time.Clock
import kotlin.time.Instant
import kotlinx.datetime.*

// Normalize typographic spaces before either grammar matching or tokenization.
private val unicodeSpaceSeparators = Regex("[\u00A0\u1680\u2000-\u200A\u202F\u205F\u3000]")

/** Rule matching thresholds. Confidence is an accumulated rule score, not a probability. */
public data class ParseOptions(public val errorLimit: Double = 1.0, public val minimumPrevalence: Double = 50.0) {
    init {
        require(errorLimit.isFinite() && errorLimit in 0.0..1.0) { "errorLimit must be in 0..1" }
        require(minimumPrevalence.isFinite() && minimumPrevalence in 0.0..100.0) { "minimumPrevalence must be in 0..100" }
    }
}

/** An immutable resolved match. Missing end/recurrence are null; months and years retain calendar meaning. */
public data class DateMatch(
    public val targetDate: LocalDateTime,
    public val instant: Instant,
    public val timeZone: TimeZone,
    public val recurrence: DateTimePeriod?,
    public val endDate: LocalDateTime?,
    public val endInstant: Instant?,
    public val remainingText: String,
    public val confidence: Int
)

/**
 * A resolved [match] and the parts of the original input that supplied it.
 *
 * [matchedRanges] are non-empty, ordered, disjoint, inclusive UTF-16 ranges for this match.
 * Use `text.substring(range)` on the exact input. Separate ranges can have title text between them.
 * Different matches can overlap or capture only part of an expression. Preview one result
 * before editing and discard stale ranges when the input changes.
 * [hasExplicitDate] and [hasExplicitTime] describe either endpoint, before reference defaults.
 * A relative offset counts by its units (days vs hours, for example). A recurrence interval
 * alone supplies neither component. The flags do not change clock or date resolution.
 */
public data class DetailedDateMatch(
    public val match: DateMatch,
    public val matchedRanges: List<IntRange>,
    public val hasExplicitDate: Boolean,
    public val hasExplicitTime: Boolean
)

/** Offline Russian/English parser. All working state is local to a parse call. */
public class DateParser(private val clock: Clock = Clock.System) {
    public fun parse(
        text: String,
        reference: Instant = clock.now(),
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        options: ParseOptions = ParseOptions()
    ): List<DateMatch> = parseNormalized(text, reference, timeZone, options, null) { match, _ -> match }

    /** Choose the field order explicitly for slash dates such as 03/04/2026. */
    public fun parse(
        text: String,
        dateOrder: DateOrder,
        reference: Instant = clock.now(),
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        options: ParseOptions = ParseOptions()
    ): List<DateMatch> = parseNormalized(text, reference, timeZone, options, dateOrder) { match, _ -> match }

    /** Like [parse], with source ranges and supplied components for highlighting an editable input. */
    public fun parseDetailed(
        text: String,
        reference: Instant = clock.now(),
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        options: ParseOptions = ParseOptions()
    ): List<DetailedDateMatch> = parseWithDetails(text, reference, timeZone, options, null)

    /** Like [parseDetailed] with an explicit field order for slash dates. */
    public fun parseDetailed(
        text: String,
        dateOrder: DateOrder,
        reference: Instant = clock.now(),
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
        options: ParseOptions = ParseOptions()
    ): List<DetailedDateMatch> = parseWithDetails(text, reference, timeZone, options, dateOrder)

    private fun parseWithDetails(
        text: String,
        reference: Instant,
        timeZone: TimeZone,
        options: ParseOptions,
        dateOrder: DateOrder?
    ): List<DetailedDateMatch> =
        parseNormalized(text, reference, timeZone, options, dateOrder, MatchSource(text), ::detailedMatch)

    /** Opt-in draft. A rejected Spanish phrase must never reach the default clock rules. */
    internal fun parseSpanishDetailed(text: String, reference: Instant, timeZone: TimeZone): List<DetailedDateMatch> =
        resolveMatches(reference, timeZone, reference.toLocalDateTime(timeZone), ::detailedMatch) {
            listOfNotNull(SpanishRecognizer.recognize(text))
        }

    private fun detailedMatch(match: DateMatch, parsed: ParsedDate) = DetailedDateMatch(
        match, parsed.matchedRanges,
        parsed.target_date.suppliedDate || parsed.max_date.suppliedDate,
        parsed.target_date.suppliedTime || parsed.max_date.suppliedTime
    )

    private fun <T> parseNormalized(
        text: String,
        reference: Instant,
        timeZone: TimeZone,
        options: ParseOptions,
        dateOrder: DateOrder?,
        source: MatchSource? = null,
        result: (DateMatch, ParsedDate) -> T
    ): List<T> {
        if (text.isBlank()) return emptyList()
        val localReference = reference.toLocalDateTime(timeZone)
        val separatedText = unicodeSpaceSeparators.replace(text, " ")
        val normalized = EnglishGrammar.normalize(separatedText, dateOrder, localReference.date, source) { start ->
            // Resolve the isolated start with its clock: 24:30 on December 31 changes the inherited year.
            parseNormalized(start, reference, timeZone, options, dateOrder) { match, _ ->
                match.targetDate.year
            }.singleOrNull()
        }
        if (normalized == EnglishGrammar.REJECTED) return emptyList()
        return resolveMatches(reference, timeZone, localReference, result) {
            ParseEngine(localReference).parseDate(normalized, options.errorLimit, options.minimumPrevalence, source)
        }
    }

    private fun <T> resolveMatches(
        reference: Instant,
        timeZone: TimeZone,
        localReference: LocalDateTime,
        result: (DateMatch, ParsedDate) -> T,
        recognize: () -> List<ParsedDate>
    ): List<T> {
        return try {
            recognize().mapNotNull { parsed ->
                if (!validExplicitDate(parsed.target_date, localReference)) return@mapNotNull null
                val recurrence = parsed.period_time.takeIf { it.hasFields() }?.toPeriod()
                if (recurrence != null && !parsed.period_time.isPositivePeriod()) return@mapNotNull null
                val instant = parsed.relativePeriod?.let { period ->
                    val shifted = reference.plus(period, timeZone)
                    val local = shifted.toLocalDateTime(timeZone)
                    val fields = parsed.target_date
                    if (fields.fixedHours != null || fields.fixedMinutes != null || fields.fixedSeconds != null) {
                        val clockFields = TimeList().apply {
                            fixedHours = fields.fixedHours
                            hours = fixedHours
                            minutes = fields.fixedMinutes
                            seconds = fields.fixedSeconds
                        }
                        resolve(clockFields, local).toInstant(timeZone)
                    } else shifted
                } ?: resolve(parsed.target_date, localReference).toInstant(timeZone)
                val start = instant.toLocalDateTime(timeZone)
                val endInstant = parsed.max_date.takeIf { it.hasFields() }?.let { fields ->
                    // A weekday day-number was computed relative to the original reference month.
                    val referenceWeekday = fields.isReferenceWeekday && fields.months == null && fields.years == null
                    val endReference = if (referenceWeekday) LocalDateTime(localReference.date, start.time) else start
                    if (!validExplicitDate(fields, endReference)) return@mapNotNull null
                    var end = resolve(fields, endReference).toInstant(timeZone)
                    if (end < instant) {
                        if (fields.hasExplicitDate || referenceWeekday) return@mapNotNull null
                        end = resolve(fields, LocalDateTime(start.date.plus(1, DateTimeUnit.DAY), start.time)).toInstant(timeZone)
                    }
                    if (end < instant) return@mapNotNull null
                    end
                }
                val match = DateMatch(
                    start, instant, timeZone, recurrence,
                    endInstant?.toLocalDateTime(timeZone), endInstant, parsed.toString(), parsed.confidence
                )
                result(match, parsed)
            }
        } catch (_: DateTimeArithmeticException) {
            emptyList()
        } catch (_: IllegalArgumentException) {
            emptyList()
        }
    }
}

private fun TimeList.hasFields(): Boolean = listOf(years, months, dates, hours, minutes, seconds).any { it != null }
private fun TimeList.isPositivePeriod(): Boolean {
    val amounts = listOf(years, months, dates, hours, minutes, seconds).map { it as Int? ?: 0 }
    return amounts.all { it >= 0 } && amounts.any { it > 0 }
}
private fun TimeList.toPeriod(): DateTimePeriod = DateTimePeriod(
    years = years as Int? ?: 0, months = months as Int? ?: 0, days = dates as Int? ?: 0,
    hours = hours as Int? ?: 0, minutes = minutes as Int? ?: 0, seconds = seconds as Int? ?: 0
)

/** Normalize only rule-generated rollover, after explicit dates have been validated. */
private fun resolve(fields: TimeList, reference: LocalDateTime): LocalDateTime {
    val year = fields.years as Int? ?: reference.year
    val month = fields.months as Int? ?: (reference.month.number - 1)
    val day = fields.dates as Int? ?: reference.day
    var date = LocalDate(year, 1, 1).plus(month, DateTimeUnit.MONTH).plus(day - 1, DateTimeUnit.DAY)
    // A fixed hour such as "9 утра" means 09:00:00. An HH:mm clock still inherits seconds.
    val wholeHour = fields.fixedHours != null && fields.minutes == null
    val minutes = fields.minutes as Int? ?: if (wholeHour) 0 else reference.minute
    val seconds = fields.seconds as Int? ?: if (wholeHour) 0 else reference.second
    val total = (fields.hours as Int? ?: reference.hour).toLong() * 3600 + minutes.toLong() * 60 + seconds
    val extraDays = total.floorDiv(86400)
    date = date.plus(extraDays.toInt(), DateTimeUnit.DAY)
    val remainder = total.mod(86400)
    return LocalDateTime(date, LocalTime((remainder / 3600).toInt(), (remainder / 60 % 60).toInt(), (remainder % 60).toInt()))
}

private fun validExplicitDate(fields: TimeList, reference: LocalDateTime): Boolean {
    if (!fields.hasExplicitDate) return true
    return runCatching {
        LocalDate(fields.years as Int? ?: reference.year, (fields.months as Int? ?: (reference.month.number - 1)) + 1, fields.dates as Int? ?: reference.day)
    }.isSuccess
}
