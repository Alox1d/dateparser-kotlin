package io.github.alox1d.dateparser.internal

/**
 * Per-call bookkeeping for parseDetailed only. Each grammar pass records the spans it rewrote.
 * Project backwards through those passes, since a later rule can consume an earlier rewrite
 * (for example, "next week and 2 days"). Unicode space substitution preserves UTF-16 offsets.
 */
internal class MatchSource(private val original: String) {
    private val passes = mutableListOf<RewritePass>()
    private val tokens = mutableListOf<IntRange>()
    private lateinit var normalized: String

    fun newPass(): RewritePass = RewritePass().also { passes.add(it) }

    fun words(text: String): List<String> {
        normalized = text
        val start = text.indexOfFirst { !it.isWhitespace() }
        if (start < 0) return emptyList()
        return word.findAll(text.trim()).map { match ->
            val value = match.value
            val offset = start + match.range.first
            // Fuzzy matching can absorb a neighbouring symbol, e.g. "#tomorrow".
            // Keep it in the title. A sign directly before a count belongs to that count.
            var first = value.indexOfFirst { it.isLetterOrDigit() }
            if (first > 0 && value[first].isDigit() && value[first - 1] in "+-−") first--
            var last = value.indexOfLast { it.isLetterOrDigit() }
            // Deleting a word must not leave the accent on its last letter behind.
            while (last >= 0 && last < value.lastIndex && value[last + 1].category in combiningMarks) last++
            tokens.add(if (first < 0) IntRange.EMPTY else (offset + first)..(offset + last))
            value
        }.toList()
    }

    fun ranges(indexes: List<Int>, expressions: List<Expression?>): List<IntRange> {
        val spans = mutableListOf<IntRange>()
        var previous: IntRange? = null
        val used = indexes.toSet()
        for (i in used.sorted()) {
            val token = tokens[i]
            if (token.isEmpty()) continue
            // markIndexes also strips particles in "Turn on tomorrow" and "Look at today".
            // Preserve those in the editor while keeping "on Friday" and "at 9am" intact.
            val next = expressions.getOrNull(i + 1)?.regex_char
            if ((next == "A" || next == "t") && i + 1 in used) {
                val cue = normalized.substring(token)
                if (cue.equals("on", true) || (next == "A" && cue.equals("at", true))) continue
            }

            var first = token.first
            var last = token.last
            for (pass in passes.asReversed()) {
                first = pass.originalIndex(first, end = false)
                last = pass.originalIndex(last, end = true)
            }
            // Normalization can swallow the sentence stop in "9am. tomorrow".
            // Keep it between highlights, but retain the final dot of "p.m.".
            val sentenceStop = original[last] == '.' && original.getOrNull(last - 2) != '.'
            if (sentenceStop) last--
            if (previous != null && (previous.last + 1 until token.first).all { normalized[it].isWhitespace() }) {
                spans[spans.lastIndex] = spans.last().first..last
            } else {
                spans.add(first..last)
            }
            previous = if (sentenceStop) null else token
        }
        return spans
    }

    private companion object {
        val combiningMarks = setOf(
            CharCategory.NON_SPACING_MARK, CharCategory.COMBINING_SPACING_MARK, CharCategory.ENCLOSING_MARK
        )
        val word = Regex("\\S+")
    }
}

/** Replacements in one pass are ordered and disjoint. Only changed spans need storage. */
internal class RewritePass {
    private class Edit(val output: IntRange, val input: IntRange, val shift: Int)
    private val edits = mutableListOf<Edit>()

    fun record(start: Int, oldLength: Int, newLength: Int) {
        val shift = edits.lastOrNull()?.shift ?: 0
        val outputStart = start + shift
        edits.add(Edit(outputStart until outputStart + newLength, start until start + oldLength,
            shift + newLength - oldLength))
    }

    fun originalIndex(index: Int, end: Boolean): Int {
        if (edits.isEmpty()) return index
        val found = edits.binarySearchBy(index) { it.output.first }
        val edit = edits.getOrNull(if (found < 0) -found - 2 else found) ?: return index
        if (index > edit.output.last) return index - edit.shift
        return if (end) edit.input.last else edit.input.first
    }
}

internal fun Regex.rewrite(
    input: String, pass: RewritePass?, offset: Int = 0, transform: (MatchResult) -> String
): String {
    if (pass == null) return replace(input, transform)
    return replace(input) { match ->
        val result = transform(match)
        if (result != match.value) pass.record(offset + match.range.first, match.value.length, result.length)
        result
    }
}
