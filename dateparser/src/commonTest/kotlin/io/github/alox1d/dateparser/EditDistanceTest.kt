package io.github.alox1d.dateparser

import io.github.alox1d.dateparser.internal.distance
import kotlin.test.Test
import kotlin.test.assertEquals

class EditDistanceTest {
    @Test fun distanceHandlesEmptyTokensAndAdjacentEdits() {
        assertEquals(0.0, distance("", ""))
        assertEquals(3.0, distance("", "abc"))
        assertEquals(3.0, distance("abc", ""))
        assertEquals(1.0, distance("tomorrow", "tomorow"))
        assertEquals(1.0, distance("завтра", "зватра"))
        assertEquals(1.0, distance("cat", "bat"))
    }

    @Test fun transpositionKeepsRestrictedEditSemantics() {
        assertEquals(1.0, distance("CA", "AC"))
        assertEquals(3.0, distance("CA", "ABC"))
    }
}
