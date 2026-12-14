package com.rachitratnammudaliar.kitchtally.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FreshStartTest {
    private val friday = LocalDate.of(2026, 12, 18)
    private fun bought(day: LocalDate, qty: Double, price: Long) = Entry(EventType.BOUGHT, day, qty, price)
    private fun used(day: LocalDate, qty: Double, uncounted: Boolean = false) = Entry(EventType.USED, day, qty, uncounted = uncounted)

    @Test
    fun usesBeforeTheNewWeekMomentAreLeftOutOfUsedAndWorth() {
        val entries = mapOf(1L to listOf(bought(friday.minusDays(1), 10.0, 1000), used(friday, 2.0, uncounted = true), used(friday, 1.0)))
        val week = Pantry.week(friday, entries) { "Other" }
        assertEquals(1.0, week.items.single().used, 0.0)
        // 1 unit of 10 for 10.00 is worth 1.00
        assertEquals(100L, week.spentMinor)
    }

    @Test
    fun uncountedUsesStillTakeFromStock() {
        val entries = listOf(bought(friday.minusDays(1), 10.0, 1000), used(friday, 2.0, uncounted = true), used(friday, 1.0))
        assertEquals(7.0, Pantry.stock(entries), 0.0)
    }

    @Test
    fun boughtThisWeekIsWhatYouPaid() {
        val entries = mapOf(1L to listOf(bought(friday, 2.0, 450)), 2L to listOf(bought(friday, 1.0, 300)))
        val week = Pantry.week(friday, entries) { "Other" }
        assertEquals(750L, week.boughtMinor)
    }

    @Test
    fun usedTodayListsWorthAndIgnoresUncounted() {
        val entries = mapOf(
            1L to listOf(bought(friday.minusDays(2), 10.0, 1000), used(friday, 3.0, uncounted = true), used(friday, 2.0)),
            2L to listOf(used(friday.minusDays(1), 1.0)),
        )
        val lines = Pantry.usedOn(friday, entries)
        assertEquals(1, lines.size)
        assertEquals(2.0, lines[0].quantity, 0.0)
        assertTrue(lines[0].worthMinor > 0)
    }
}
