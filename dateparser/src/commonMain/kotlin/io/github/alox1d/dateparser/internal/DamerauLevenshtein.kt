package io.github.alox1d.dateparser.internal

/** Unit-cost edit distance with one edit for an adjacent transposition (optimal string alignment). */
internal fun distance(left: String, right: String): Double {
    if (left.isEmpty()) return right.length.toDouble()
    if (right.isEmpty()) return left.length.toDouble()

    var twoRowsBack = IntArray(right.length + 1)
    var previous = IntArray(right.length + 1) { it }
    var current = IntArray(right.length + 1)

    for (i in 1..left.length) {
        current[0] = i
        for (j in 1..right.length) {
            val replacementCost = if (left[i - 1] == right[j - 1]) 0 else 1
            var best = minOf(previous[j] + 1, current[j - 1] + 1, previous[j - 1] + replacementCost)
            if (i > 1 && j > 1 && left[i - 1] == right[j - 2] && left[i - 2] == right[j - 1]) {
                best = minOf(best, twoRowsBack[j - 2] + 1)
            }
            current[j] = best
        }
        val rowToReuse = twoRowsBack
        twoRowsBack = previous
        previous = current
        current = rowToReuse
    }
    return previous[right.length].toDouble()
}
