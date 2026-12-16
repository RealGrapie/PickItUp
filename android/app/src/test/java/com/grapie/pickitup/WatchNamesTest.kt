package com.grapie.pickitup

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchNamesTest {
    @Test fun transliterates() {
        assertEquals("Mama", WatchNames.ascii("Мама"))
        assertEquals("Papa", WatchNames.ascii("Папа"))
        assertEquals("Zhenya i Mama", WatchNames.ascii("Женя и Мама"))
        assertEquals("Mom", WatchNames.ascii("Mom 😀"))
    }

    private fun day(n: Int) = Barcode("C$n", "V $n", 0, CodeFormat.QR, n * Barcode.DAY_MS)

    @Test fun daysEndWithTheLastDaysEnd() {
        assertEquals("86400|C1|V 1\n172800|C2|V 2\n259200|", WatchNames.days(listOf(day(1), day(2)), 3 * Barcode.DAY_MS))
        // Only today's code left: just the end.
        assertEquals("86400|", WatchNames.days(emptyList(), Barcode.DAY_MS))
    }

    @Test fun noEndWhenDaysAreCut() {
        val five = (1..5).map(::day)
        val s = WatchNames.days(five, 6 * Barcode.DAY_MS)
        assertEquals(4, s.lines().size)
        assertTrue(s.lines().all { it.count { c -> c == '|' } == 2 })
    }

    @Test fun dayCodeExpiresAfterItsDay() {
        val b = day(1)
        assertFalse(b.expired(Barcode.DAY_MS))
        assertFalse(b.expired(2 * Barcode.DAY_MS - 1))
        assertTrue(b.expired(2 * Barcode.DAY_MS))
        assertFalse(Barcode("X", "X", 0).expired(Long.MAX_VALUE))  // Ozon
    }
}
