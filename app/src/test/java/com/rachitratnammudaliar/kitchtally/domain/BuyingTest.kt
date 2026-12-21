package com.rachitratnammudaliar.kitchtally.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class BuyingTest {
    private val d = LocalDate.of(2026, 12, 21)

    @Test fun ean13() = assertEquals(Barcodes.Read.Product("4006381333931"), Barcodes.read("4006381333931"))
    @Test fun lithuanianEan() = assertEquals(Barcodes.Read.Product("4770149200017"), Barcodes.read("4770149200017"))
    @Test fun ean8() = assertEquals(Barcodes.Read.Product("96385074"), Barcodes.read("96385074"))
    @Test fun upcBecomesEan13() = assertEquals(Barcodes.Read.Product("0036000291452"), Barcodes.read("036000291452"))
    @Test fun gtin14WithLeadingZero() = assertEquals(Barcodes.Read.Product("4006381333931"), Barcodes.read("04006381333931"))
    @Test fun wrongCheckDigit() = assertEquals(Barcodes.Read.NotProduct, Barcodes.read("4006381333932"))
    @Test fun qrText() = assertEquals(Barcodes.Read.NotProduct, Barcodes.read("https://example.com"))
    @Test fun emptyOrNull() { assertEquals(Barcodes.Read.NotProduct, Barcodes.read(null)); assertEquals(Barcodes.Read.NotProduct, Barcodes.read(" ")) }
    @Test fun shopWeighingLabel() = assertEquals(Barcodes.Read.Weighed, Barcodes.read("2001234012348"))
    @Test fun usWeighedUpc() = assertEquals(Barcodes.Read.Weighed, Barcodes.read("212345678909"))
    @Test fun spacesIgnored() = assertEquals(Barcodes.Read.Product("4006381333931"), Barcodes.read(" 4006381 333931 "))

    @Test fun usualBuysByCountThenRecent() {
        val m = mapOf(
            1L to listOf(Entry(EventType.BOUGHT, d.minusDays(3), 1.0), Entry(EventType.BOUGHT, d.minusDays(10), 1.0)),
            2L to listOf(Entry(EventType.BOUGHT, d.minusDays(1), 1.0)),
            3L to listOf(Entry(EventType.BOUGHT, d.minusDays(5), 1.0)),
            4L to listOf(Entry(EventType.BOUGHT, d.minusDays(400), 1.0), Entry(EventType.USED, d, 1.0)),
        )
        assertEquals(listOf(1L, 2L, 3L), UsualBuys.ids(m, d))
        assertEquals(listOf(1L), UsualBuys.ids(m, d, limit = 1))
    }

    @Test fun tripTotalsAndDifference() {
        val lines = listOf(TripLine(1, 2.0, 158), TripLine(2, 1.0, null), TripLine(3, 1.0, 289, onSale = true))
        assertEquals(447L, Trip.totalMinor(lines))
        assertEquals(0L, Trip.differenceMinor(lines, 447))
        assertEquals(120L, Trip.differenceMinor(lines, 567))
        assertEquals(-47L, Trip.differenceMinor(lines, 400))
    }

    @Test fun tripSameItemTwiceAddsUp() {
        val a = Trip.add(listOf(TripLine(1, 1.0, 100)), TripLine(1, 2.0, 180, onSale = true))
        assertEquals(listOf(TripLine(1, 3.0, 280, onSale = true)), a)
        assertEquals(2, Trip.add(a, TripLine(2, 1.0, null)).size)
        assertNull(Trip.add(listOf(TripLine(5, 1.0, null)), TripLine(5, 1.0, null)).single().priceMinor)
    }

    @Test fun budgetLeft() {
        assertEquals(BudgetCheck.Left(400, 300), BudgetCheck.after(1500, 800, 400))
        assertEquals(BudgetCheck.Left(400, -100), BudgetCheck.after(1000, 700, 400))
        assertNull(BudgetCheck.after(0, 700, 400).leftMinor)
    }

    @Test fun salePriceIsNotTheUsualPrice() {
        val e = listOf(Entry(EventType.BOUGHT, d.minusDays(9), 1.0, 199), Entry(EventType.BOUGHT, d, 1.0, 99, onSale = true))
        assertEquals(199L, Pantry.lastPriced(e)?.priceMinor)
        assertEquals(199L, Pantry.priceFor(e, 1.0))
        assertFalse(Pantry.lastPriced(e)!!.onSale)
    }

    @Test fun onlySalePricesStillGiveAPrice() {
        val e = listOf(Entry(EventType.BOUGHT, d, 2.0, 150, onSale = true))
        assertEquals(150L, Pantry.priceFor(e, 2.0))
        assertTrue(Pantry.lastPriced(e)!!.onSale)
    }

    @Test fun saleIsNotCheaperElsewhere() {
        val e = listOf(Entry(EventType.BOUGHT, d, 1.0, 99, "Lidl", onSale = true), Entry(EventType.BOUGHT, d, 1.0, 150, "Rimi"))
        assertNull(Pantry.cheaperElsewhere(e, QtyUnit.PIECE, 189, "IKI", d)?.takeIf { it.shop == "Lidl" })
        assertEquals("Rimi", Pantry.cheaperElsewhere(e, QtyUnit.PIECE, 189, "IKI", d)?.shop)
    }

    @Test fun inventoryUsesWhatWasReallyPaidIncludingSales() {
        val e = listOf(Entry(EventType.BOUGHT, d, 1.0, 200), Entry(EventType.BOUGHT, d, 1.0, 100, onSale = true))
        assertEquals(300L, Inventory.worthMinor(e, 2.0))
    }

    @Test fun freeThingsCountAtTheirValueInInventory() {
        val e = listOf(Entry(EventType.BOUGHT, d, 5.0, null, free = true, valueMinor = 300))
        assertEquals(180L, Inventory.worthMinor(e, 3.0))
    }

    @Test fun freeWithoutValueUsesWhatYouPaidBefore() {
        val e = listOf(Entry(EventType.BOUGHT, d.minusDays(5), 2.0, 200), Entry(EventType.BOUGHT, d, 4.0, null, free = true))
        assertEquals(500L, Inventory.worthMinor(e, 5.0))
    }

    @Test fun freeWithoutAnyPriceIsUnknown() = assertNull(Inventory.worthMinor(listOf(Entry(EventType.BOUGHT, d, 4.0, null, free = true)), 4.0))

    @Test fun freeIsNotSpending() {
        val m = mapOf(1L to listOf(Entry(EventType.BOUGHT, d, 5.0, null, free = true, valueMinor = 300), Entry(EventType.BOUGHT, d, 1.0, 120)))
        assertEquals(120L, Pantry.spentBetween(m, d, d))
        assertEquals(300L, Inventory.freeMinor(m))
        assertEquals(1, Inventory.freeCount(m))
    }

    @Test fun freeIsNotTheUsualPriceOrUsualBuy() {
        val e = listOf(Entry(EventType.BOUGHT, d.minusDays(3), 1.0, 150, "IKI"), Entry(EventType.BOUGHT, d, 6.0, null, free = true, valueMinor = 600))
        assertEquals(150L, Pantry.priceFor(e, 1.0))
        assertEquals("IKI", Pantry.lastBought(e)?.shop)
        assertEquals(emptyList<Long>(), UsualBuys.ids(mapOf(9L to listOf(Entry(EventType.BOUGHT, d, 1.0, null, free = true))), d))
    }
}

class WasteTest {
    private val d = LocalDate.of(2026, 12, 21)

    @Test fun thrownIsWasteNotUse() {
        val e = listOf(
            Entry(EventType.BOUGHT, d.minusDays(5), 10.0, 300),
            Entry(EventType.USED, d, 2.0, id = 7, thrown = true, reason = "Expired"),
            Entry(EventType.USED, d, 3.0),
        )
        val m = mapOf(1L to e)
        val waste = Waste.between(m, d.minusDays(6), d)
        assertEquals(listOf(Thrown(1, 7, d, 2.0, 60, "Expired")), waste)
        assertEquals(60L, Waste.totalMinor(waste))
        val week = Pantry.week(d.minusDays(6), m, isLong = { false }, isStock = { false }, categoryOf = { "Other" })
        assertEquals(3.0, week.items.single().used, 0.0)
        assertEquals(5.0, Pantry.stock(e), 0.0)
    }
}
