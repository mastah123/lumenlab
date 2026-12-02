package com.lumenlab.app.camera

import org.junit.Assert.assertEquals
import org.junit.Test

class ParTest {
    @Test fun everyRowIsVisitedExactlyOnce() {
        val n = 1000
        val hits = IntArray(n)
        Par.rows(n) { s, e -> for (i in s until e) hits[i]++ }
        assertEquals(n, hits.count { it == 1 })
    }

    @Test fun smallAndEmptyRangesWork() {
        val hits = IntArray(5)
        Par.rows(5) { s, e -> for (i in s until e) hits[i]++ }
        assertEquals(5, hits.sum())
        Par.rows(0) { _, _ -> throw IllegalStateException("must not run") }
    }

    @Test fun parallelSumMatchesPlainSum() {
        val data = IntArray(100_000) { it % 97 }
        val out = IntArray(data.size)
        Par.rows(data.size) { s, e -> for (i in s until e) out[i] = data[i] * 2 }
        assertEquals(data.sum() * 2L, out.sumOf { it.toLong() })
    }

    @Test fun mapKeepsOrderAndSubmitReturnsValue() {
        assertEquals(listOf(0, 1, 4, 9), Par.map(4) { it * it })
        assertEquals(42, Par.submit { 6 * 7 }.get())
    }
}
