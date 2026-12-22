package com.rachitratnammudaliar.kitchtally.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class WeekListsTest {
    private val mon = LocalDate.of(2026, 12, 21)
    private fun buy(d: LocalDate, q: Double, p: Long?, id: Long, free: Boolean = false, value: Long? = null, brand: String = "") =
        Entry(EventType.BOUGHT, d, q, priceMinor = p, id = id, free = free, valueMinor = value, brand = brand)
    private fun use(d: LocalDate, q: Double, thrown: Boolean = false, shared: Boolean = false, uncounted: Boolean = false) =
        Entry(if (shared) EventType.SHARED else EventType.USED, d, q, thrown = thrown, uncounted = uncounted)

    @Test fun boughtListShowsPaidAndWorth() {
        val s = WeekLists.of(mon, mapOf(
            1L to listOf(buy(mon, 1.0, 289, 1)),
            2L to listOf(buy(mon.plusDays(2), 1.0, null, 2, free = true, value = 500)),
        ))
        assertEquals(2, s.bought.size)
        assertEquals(289L, s.paidMinor)
        assertEquals(789L, s.boughtWorthMinor)
        assertEquals(2L, s.bought.first().itemId) // newest first
        assertNull(s.bought.first().paidMinor)
    }

    @Test fun boughtOutsideWeekIsLeftOut() {
        val s = WeekLists.of(mon, mapOf(1L to listOf(buy(mon.minusDays(1), 1.0, 100, 1), buy(mon.plusDays(7), 1.0, 100, 2))))
        assertEquals(0, s.bought.size)
    }

    @Test fun consumedWorthIsAmountTimesAveragePrice() {
        // 10 eggs for €3 → 30c each; 4 eaten this week → €1.20
        val s = WeekLists.of(mon, mapOf(10L to listOf(buy(mon.minusDays(3), 10.0, 300, 1), use(mon, 2.0), use(mon.plusDays(1), 1.0), use(mon.plusDays(2), 1.0, shared = true))))
        assertEquals(1, s.used.size)
        assertEquals(4.0, s.used[0].quantity, 0.0)
        assertEquals(1.0, s.used[0].shared, 0.0)
        assertEquals(3, s.used[0].times)
        assertEquals(120L, s.usedWorthMinor)
    }

    @Test fun thrownAndUncountedAreNotConsumed() {
        val s = WeekLists.of(mon, mapOf(1L to listOf(buy(mon, 2.0, 200, 1), use(mon, 1.0, thrown = true), use(mon, 1.0, uncounted = true))))
        assertEquals(0, s.used.size)
    }

    @Test fun freeItemsAreValuedAtTheirWorth() {
        val s = WeekLists.of(mon, mapOf(1L to listOf(buy(mon, 4.0, null, 1, free = true, value = 400), use(mon, 1.0))))
        assertEquals(100L, s.usedWorthMinor)
        assertEquals(0L, s.paidMinor)
    }

    @Test fun unpricedUseIsCountedButNotValued() {
        val s = WeekLists.of(mon, mapOf(1L to listOf(buy(mon, 1.0, null, 1), use(mon, 1.0))))
        assertEquals(1, s.used.size)
        assertNull(s.used[0].worthMinor)
        assertEquals(1, s.usedUnpriced)
    }

    @Test fun freshStartCutsTheWeek() {
        val s = WeekLists.of(mon, mapOf(1L to listOf(buy(mon, 1.0, 100, 1), buy(mon.plusDays(3), 1.0, 200, 2))), freshFrom = mon.plusDays(2))
        assertEquals(1, s.bought.size)
        assertEquals(200L, s.paidMinor)
    }

    @Test fun compareWithLastWeek() {
        val f = { m: Long -> "€" + m / 100 }
        assertEquals("↑ €2 vs last week", WeekLists.compare(500, 300, f))
        assertEquals("↓ €1 vs last week", WeekLists.compare(200, 300, f))
        assertEquals("Same as last week", WeekLists.compare(300, 300, f))
        assertNull(WeekLists.compare(300, 0, f))
    }
}
