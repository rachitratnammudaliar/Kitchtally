package com.rachitratnammudaliar.kitchtally.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class StockTest {
    private val day0 = LocalDate.of(2026, 12, 1)
    private val bought = Entry(EventType.BOUGHT, day0, 5.0, priceMinor = 1000)

    @Test fun neverBoughtHasNoStock() = assertNull(Stock.summary(emptyList(), day0, 0.0, 1.0))

    @Test fun countsDaysFromTheDayItWasBought() {
        val s = Stock.summary(listOf(bought), day0.plusDays(11), 5.0, 1.0)!!
        assertEquals(12L, s.dayNumber)
        assertEquals(5.0, s.packets, 0.0)
        assertNull(s.daysPerPacket)
        assertNull(s.costPerDayMinor)
    }

    @Test fun finishedPacketsTeachHowLongOneLastsAndWhatADayCosts() {
        val entries = listOf(bought, Entry(EventType.USED, day0.plusDays(4), 1.0), Entry(EventType.USED, day0.plusDays(8), 1.0))
        val s = Stock.summary(entries, day0.plusDays(8), 3.0, 1.0)!!
        assertEquals(4.0, s.daysPerPacket!!, 0.001)
        assertEquals(50L, s.costPerDayMinor) // 200 cents a packet over 4 days
        assertEquals(day0.plusDays(20), s.runsOut) // 3 packets x 4 days from day 8
    }

    @Test fun missingPriceMeansNoCostPerDay() {
        val entries = listOf(Entry(EventType.BOUGHT, day0, 5.0), Entry(EventType.USED, day0.plusDays(4), 1.0))
        val s = Stock.summary(entries, day0.plusDays(4), 4.0, 1.0)!!
        assertNull(s.costPerDayMinor)
    }

    @Test fun whenEverythingIsFinishedItSaysHowLongTheWholeStockLasted() {
        val entries = listOf(Entry(EventType.BOUGHT, day0, 2.0, priceMinor = 400), Entry(EventType.USED, day0.plusDays(5), 1.0), Entry(EventType.USED, day0.plusDays(9), 1.0))
        val s = Stock.summary(entries, day0.plusDays(10), 0.0, 1.0)!!
        assertEquals(10L, s.finishedAfterDays)
        assertNull(s.runsOut)
    }

    @Test fun onlyTheLatestPurchaseCounts() {
        val entries = listOf(bought, Entry(EventType.BOUGHT, day0.plusDays(30), 3.0, priceMinor = 600))
        val s = Stock.summary(entries, day0.plusDays(31), 3.0, 1.0)!!
        assertEquals(day0.plusDays(30), s.startDay)
        assertEquals(3.0, s.packets, 0.0)
    }
}
