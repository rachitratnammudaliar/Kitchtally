package com.rachitratnammudaliar.kitchtally.domain

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class BatchCostsTest {
    private val d = LocalDate.of(2026, 12, 28)
    private val chicken = Entry(EventType.BOUGHT, d, 1000.0, 180L, onSale = true, brand = "A")
    private val half = Entry(EventType.USED, d, 500.0)
    private fun week(e: List<Entry>) = WeekLists.of(d, mapOf(1L to e))

    @Test fun chickenIgnoresExhaustedAndFuturePurchases() {
        val history = listOf(chicken.copy(date = d.minusDays(2), priceMinor = 620L),
            half.copy(date = d.minusDays(1), quantity = 1000.0), chicken, half)
        assertEquals(90L, week(history).usedWorthMinor)
        assertEquals(90L, Inventory.worthMinor(history, 500.0))
        assertEquals(90L, Brands.worthMinor(history))
        assertEquals(180L, Brands.stock(history, 1000).single().unitPriceMinor)
        assertEquals(90L, week(history + chicken.copy(date = d.plusDays(2), priceMinor = 900L)).usedWorthMinor)
    }

    @Test fun selectedBrandThenOldest() {
        val e = listOf(chicken, chicken.copy(brand = "B", priceMinor = 400L),
            half.copy(brand = "b", quantity = 1500.0))
        assertEquals(490L, week(e).usedWorthMinor)
        assertEquals(90L, Brands.worthMinor(e))
    }

    @Test fun splitCentsAndWaste() {
        val e = listOf(chicken.copy(quantity = 3.0, priceMinor = 100L),
            half.copy(quantity = 1.0), half.copy(quantity = 1.0, thrown = true))
        assertEquals(33L, week(e).usedWorthMinor)
        assertEquals(34L, Waste.totalMinor(Waste.between(mapOf(1L to e), d, d)))
        assertEquals(33L, Inventory.worthMinor(e, 1.0))
        assertEquals(33L, Pantry.spendBetween(e, d, d))
    }

    @Test fun noRetroactivePriceForMissingStock() {
        val e = listOf(half, chicken.copy(date = d.plusDays(1)))
        assertNull(week(e).used.single().worthMinor)
        assertEquals(90L, Inventory.worthMinor(e, 500.0))
    }

    @Test fun freeValueNeverCountsAsSpendingEvenWithStalePrice() {
        val e = listOf(chicken.copy(free = true, valueMinor = 250L), half)
        assertEquals(125L, week(e).usedWorthMinor)
        assertEquals(0L, Pantry.spentBetween(mapOf(1L to e), d, d))
        assertEquals(0L, Pantry.spendBetween(e, d, d))
        assertNull(Pantry.lastPriced(e))
    }

    @Test fun distinctReceiptLines() {
        val a = TripLine(1L, 1.0, 180L, brand = "A")
        assertEquals(2, Trip.add(listOf(a), a.copy(brand = "B")).size)
        assertEquals(2, Trip.add(listOf(a), a.copy(priceMinor = null)).size)
    }
    @Test fun halfCentUsesAndInventoryReconcileToTheReceipt() {
        val cream = listOf(Entry(EventType.BOUGHT,d,1.0,1290L),Entry(EventType.USED,d,0.25))
        assertEquals(323L,week(cream).usedWorthMinor)
        assertEquals(967L,Inventory.worthMinor(cream,0.75))
        val pasta = listOf(Entry(EventType.BOUGHT,d,2.0,158L),Entry(EventType.USED,d,0.5),
            Entry(EventType.SHARED,d,0.5),Entry(EventType.USED,d,0.5))
        assertEquals(119L,week(pasta).usedWorthMinor)
        assertEquals(39L,Inventory.worthMinor(pasta,0.5))
        val toppedUp = pasta + Entry(EventType.BOUGHT,d,1.0,79L)
        assertEquals(118L,Inventory.worthMinor(toppedUp,1.5))
        assertEquals(237L,week(toppedUp).usedWorthMinor + requireNotNull(Inventory.worthMinor(toppedUp,1.5)))
    }
}
