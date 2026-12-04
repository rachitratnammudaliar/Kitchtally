package com.rachitratnammudaliar.kitchtally.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PlanListTest {
    @Test fun roundTrips() {
        val list = listOf(PlannedBuy("Pasta", 5.0, 1000, true), PlannedBuy("Milk | fresh", 2.0, 250))
        val back = PlanList.decode(PlanList.encode(list))
        assertEquals(2, back.size)
        assertEquals(PlannedBuy("Pasta", 5.0, 1000, true), back[0])
        assertEquals("Milk   fresh", back[1].name)
    }

    @Test fun emptyTextIsEmptyList() = assertEquals(0, PlanList.decode("").size)

    @Test fun totalsSplitStockFromEveryday() {
        val list = listOf(PlannedBuy("Pasta", 5.0, 1000, true), PlannedBuy("Milk", 2.0, 250))
        assertEquals(1250L, PlanList.totalMinor(list))
        assertEquals(1000L, PlanList.totalMinor(list, true))
        assertEquals(250L, PlanList.totalMinor(list, false))
    }

    @Test fun stockFinishedCountsOnlyWhatWasUsed() {
        val d = java.time.LocalDate.of(2026, 12, 1)
        val all = listOf(Entry(EventType.BOUGHT, d, 5.0, priceMinor = 1000), Entry(EventType.USED, d.plusDays(3), 2.0))
        assertEquals(400L, Pantry.stockFinishedMinor(all, all.filter { it.type == EventType.USED }))
    }
}

class ShopListTest {
    @Test fun plannedBuyKeepsItsShop() {
        val back = PlanList.decode(PlanList.encode(listOf(PlannedBuy("Pasta", 5.0, 1000, true, "Maxima"))))
        assertEquals("Maxima", back[0].shop)
    }

    @Test fun oldPlanLinesWithoutAShopStillLoad() = assertEquals("", PlanList.decode("Milk|2.0|250|0")[0].shop)

    @Test fun shopsRoundTrip() {
        val shops = listOf(ShopLogo("Maxima", "shop-1.png"), ShopLogo("Lidl"))
        assertEquals(shops, PlanList.decodeShops(PlanList.encodeShops(shops)))
    }
}

class MonthStartTest {
    private val today = java.time.LocalDate.of(2026, 12, 20)

    @Test fun withoutAButtonItIsTheFirstOfTheMonth() = assertEquals(java.time.LocalDate.of(2026, 12, 1), Pantry.monthStart(today, null))

    @Test fun startNewMonthCountsFromThatDay() {
        val pressed = java.time.LocalDate.of(2026, 12, 15)
        assertEquals(pressed, Pantry.monthStart(today, pressed))
    }

    @Test fun anOldPressFallsBackToTheCalendarMonth() = assertEquals(java.time.LocalDate.of(2026, 12, 1), Pantry.monthStart(today, java.time.LocalDate.of(2026, 11, 10)))
}
