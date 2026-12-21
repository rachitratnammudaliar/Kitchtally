package com.rachitratnammudaliar.kitchtally.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class VoiceTest {
    private val eggs = VoiceItem(1, "Eggs", QtyUnit.PIECE)
    private val rice = VoiceItem(2, "Basmati rice", QtyUnit.KG)
    private val milk = VoiceItem(3, "Milk", QtyUnit.LEVEL)
    private val pasta = VoiceItem(4, "Spaghetti", QtyUnit.PACKET)
    private val coffee = VoiceItem(5, "Coffee", QtyUnit.PACKET)
    private val noodles = VoiceItem(6, "Instant noodles", QtyUnit.PACKET)
    private val items = listOf(eggs, rice, milk, pasta, coffee, noodles)

    private fun p(text: String) = Voice.parse(text, items)

    @Test fun usesAnItemWithANumber() = assertEquals(Heard.Use(1, 2.0), p("ate 2 eggs"))
    @Test fun numberWords() = assertEquals(Heard.Use(1, 3.0), p("I had three eggs today"))
    @Test fun noAmountMeansOneTap() = assertEquals(Heard.Use(4, null), p("cooked spaghetti"))
    @Test fun itemNameAloneIsAUse() = assertEquals(Heard.Use(1, 2.0), p("2 eggs"))
    @Test fun gramsForAKgItem() = assertEquals(Heard.Use(2, 0.2), p("used 200g of rice"))
    @Test fun gramsSpokenAsWord() = assertEquals(Heard.Use(2, 0.25), p("used 250 grams basmati rice"))
    @Test fun halfOfAPacket() = assertEquals(Heard.Use(4, 0.5), p("ate half a packet of spaghetti"))
    @Test fun percentOfMilk() = assertEquals(Heard.Use(3, 0.25), p("drank 25% of the milk"))
    @Test fun sharedWithFriends() = assertEquals(Heard.Use(1, 4.0, shared = true), p("shared 4 eggs with friends"))
    @Test fun partialNameMatches() = assertEquals(Heard.Use(2, null), p("ate rice"))
    @Test fun pluralOfAName() = assertEquals(Heard.Use(6, 2.0), p("had 2 instant noodle"))

    @Test fun boughtWithEuros() = assertEquals(Heard.Buy(2, null, 300), p("bought rice for 3 euros"))
    @Test fun boughtWithAmountAndDecimalPrice() = assertEquals(Heard.Buy(4, 2.0, 350), p("bought 2 spaghetti for 3.50"))
    @Test fun commaDecimal() = assertEquals(Heard.Buy(1, 10.0, 289), p("got 10 eggs 2,89 euro"))
    @Test fun euroSign() = assertEquals(Heard.Buy(1, 10.0, 289), p("bought 10 eggs €2.89"))
    @Test fun eurosAndCents() = assertEquals(Heard.Buy(3, null, 125), p("bought milk 1 euro 25"))
    @Test fun priceWithoutVerbOnAnItemIsABuy() = assertEquals(Heard.Buy(1, 10.0, 299), p("10 eggs 2.99 euro"))

    @Test fun kebabOutside() {
        val h = p("I ate a kebab outside for 6 euro 50") as Heard.Quick
        assertEquals(650L, h.priceMinor)
        assertEquals(QuickTag.EATING_OUT, h.tag)
        assertEquals("Kebab outside", h.note)
    }

    @Test fun outsideWinsOverAPantryItem() {
        val h = p("had coffee outside 2.40 euro") as Heard.Quick
        assertEquals(240L, h.priceMinor)
        assertEquals(QuickTag.EATING_OUT, h.tag)
    }

    @Test fun drinkWithPriceAfterUseIsAQuickLog() {
        val h = p("had a coffee 2 euros") as Heard.Quick
        assertEquals(200L, h.priceMinor)
    }

    @Test fun snackWithoutPrice() {
        val h = p("ate some chips") as Heard.Quick
        assertNull(h.priceMinor)
        assertEquals(QuickTag.SNACK, h.tag)
        assertEquals("Chips", h.note)
    }

    @Test fun centsOnly() = assertEquals(80L, (p("chocolate bar 80 cents") as Heard.Quick).priceMinor)

    @Test fun unknownFoodIsOther() {
        val h = p("random sandwich from a friend") as Heard.Quick
        assertEquals(QuickTag.OTHER, h.tag)
        assertTrue(h.note.contains("sandwich"))
    }

    @Test fun gotForFree() = assertEquals(Heard.Buy(6, 5.0, null, free = true), p("got 5 instant noodles for free"))
    @Test fun friendsLeftMe() = assertEquals(Heard.Buy(2, 2.0, null, free = true), p("friends left me 2 kg rice"))
    @Test fun sharedIsStillShared() = assertEquals(Heard.Use(1, 4.0, shared = true), p("shared 4 eggs with friends"))
    @Test fun threwAway() = assertEquals(Heard.Throw(1, 2.0, ""), p("threw away 2 eggs"))
    @Test fun milkExpired() = assertEquals(Heard.Throw(3, null, "Expired"), p("the milk expired"))
    @Test fun tomatoesWentBad() = assertEquals(Heard.Throw(7, 3.0, "Went bad"), Voice.parse("3 tomatoes went bad", items + VoiceItem(7, "Tomatoes", QtyUnit.PIECE)))
    @Test fun emptyIsNothing() = assertNull(p("   "))
    @Test fun noItemsStillLogs() = assertTrue(Voice.parse("ate 2 eggs", emptyList()) is Heard.Quick)
    @Test fun longestNameWins() = assertEquals(Heard.Use(6, 1.0), Voice.parse("ate one instant noodles", items + VoiceItem(7, "Noodles", QtyUnit.PACKET)))
}

class ExtrasTest {
    private val d = LocalDate.of(2026, 12, 21)

    @Test fun inventoryWorthAtAveragePrice() {
        val e = listOf(Entry(EventType.BOUGHT, d, 3.0, 300), Entry(EventType.USED, d, 1.0))
        assertEquals(200L, Inventory.worthMinor(e, 2.0))
    }

    @Test fun inventoryAveragesTwoPurchases() {
        val e = listOf(Entry(EventType.BOUGHT, d, 1.0, 100), Entry(EventType.BOUGHT, d, 1.0, 300))
        assertEquals(400L, Inventory.worthMinor(e, 2.0))
    }

    @Test fun inventoryWithoutPriceIsUnknown() = assertNull(Inventory.worthMinor(listOf(Entry(EventType.BOUGHT, d, 2.0)), 2.0))
    @Test fun inventoryEmptyIsZero() = assertEquals(0L, Inventory.worthMinor(listOf(Entry(EventType.BOUGHT, d, 2.0, 200)), 0.0))

    @Test fun summaryAndGroups() {
        val lines = listOf(
            Inventory.Line(1, "Staples", 500, long = false, low = false),
            Inventory.Line(2, "Personal care", 1290, long = true, low = false),
            Inventory.Line(3, "Staples", null, long = false, low = true),
        )
        val s = Inventory.summary(lines)
        assertEquals(1790L, s.totalMinor)
        assertEquals(1290L, s.longMinor)
        assertEquals(500L, s.everydayMinor)
        assertEquals(1, s.unpriced)
        assertEquals(listOf("Personal care", "Staples"), Inventory.byCategory(lines).map { it.first })
    }

    @Test fun extrasInAWeek() {
        val x = listOf(Extra(d, 650, QuickTag.EATING_OUT), Extra(d.plusDays(7), 300, QuickTag.SNACK), Extra(d.plusDays(2), null, QuickTag.OTHER, "Free lunch"))
        val week = Extras.between(x, d, d.plusDays(6))
        assertEquals(2, week.size)
        assertEquals(650L, Extras.totalMinor(week))
        assertEquals("Free lunch", Extras.title(week[1]))
        assertEquals("Eating out", Extras.title(week[0]))
    }
}
