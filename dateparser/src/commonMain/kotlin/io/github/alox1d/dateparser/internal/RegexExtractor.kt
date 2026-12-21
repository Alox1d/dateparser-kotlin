package io.github.alox1d.dateparser.internal

import kotlin.math.abs

internal object RegexExtractor {
    private val relativeDays by lazy {
        Loader.LoadExpressions().flatMap { it.expressions }.filter { !it.is_regex && it.regex_char == "A" }
    }
    private val periodUnits by lazy {
        val unitKinds = setOf("s", "m", "h", "d", "w", "K", "y")
        Loader.LoadExpressions().flatMap { it.expressions }
            .filter { !it.is_regex && it.value == 0.0 && it.regex_char in unitKinds }
    }
    private fun matchingText(text: String): String {
        val token = text.trim { it in ",.;!?()" }
        if (token.length <= 1 || !token.startsWith('−')) return token
        val digits = token.substring(1)
        // Normalize a numeric minus for parsing while keeping the original title token.
        return if (digits.all { it in '0'..'9' }) "-$digits" else token
    }
    fun parsingText(expression: Expression): String {
        if (!expression.is_regex) return expression.text
        val value = matchingText(expression.text)
        val separator = expression.text.lastOrNull()?.takeIf { it == ',' || it == '.' }
        return value + (separator?.toString() ?: "")
    }
    fun extractRegexChars(string: String, errorLimit: Double, source: MatchSource? = null): ArrayList<Expression?> {
        val words = source?.words(string) ?: string.trim().split(Regex("\\s+"))
        val expressions = arrayListOf<Expression?>()
        var inPeriodContext = false
        for ((wordIndex, original) in words.withIndex()) {
            val token = matchingText(original)
            val word = token.lowercase()
            // "2 дня" is a day count; "5 часов дня" retains the afternoon rule.
            if (word == "дня" && wordIndex > 0 && matchingText(words[wordIndex - 1]).toIntOrNull() != null) {
                expressions.add(Expression(original, "d", 0.0, 0.0, 0.0))
                continue
            }
            val digits = token.removePrefix("-")
            // Four digits can be a year or a count; use the following recognized duration unit.
            val periodCount = inPeriodContext && wordIndex + 1 < words.size &&
                digits.length == 4 && digits.all { it in '0'..'9' } &&
                isPeriodUnit(matchingText(words[wordIndex + 1]).lowercase(), errorLimit)
            var found: Expression? = null
            for (cluster in Loader.LoadExpressions().asReversed()) {
                for (rule in cluster.expressions.asReversed()) {
                    if (rule.regex_char == "N" && periodCount) continue
                    val matches = if (rule.is_regex) rule.regex!!.matches(token) ||
                        (rule.regex_char in listOf("n", "N") && token.startsWith("-") && rule.regex.matches(token.drop(1)))
                        else matchesLiteral(rule, word, errorLimit)
                    if (matches) { found = rule.copy(text = original); break }
                }
                if (found != null) break
            }
            // "in" and "after" share the offset cue C. In "Log in tomorrow" the particle
            // belongs to the title and must not shift the day or start a duration count.
            if (word == "in" && wordIndex < words.lastIndex) {
                val next = matchingText(words[wordIndex + 1]).lowercase()
                if (relativeDays.any { matchesLiteral(it, next, errorLimit) }) found = null
            }
            expressions.add(found ?: Expression(original, ".", 0.0, 0.0, 0.0))
            if (found?.regex_char in setOf("C", "E")) inPeriodContext = true
            if (found?.regex_char == "I" || word in setOf("or", "then") || original.lastOrNull() in setOf(',', ';')) {
                inPeriodContext = false
            }
        }
        return expressions
    }

    private fun isPeriodUnit(word: String, errorLimit: Double): Boolean =
        word == "дня" || periodUnits.any { matchesLiteral(it, word, errorLimit) }

    private fun matchesLiteral(rule: Expression, word: String, errorLimit: Double): Boolean {
        if (rule.text == word) return true
        val limit = rule.errors_limit * errorLimit
        // A non-identical word needs at least one edit; length differences need insertions or deletions.
        return limit >= 1 && abs(rule.text.length - word.length) <= limit &&
            distance(rule.text, word) <= limit
    }
}
