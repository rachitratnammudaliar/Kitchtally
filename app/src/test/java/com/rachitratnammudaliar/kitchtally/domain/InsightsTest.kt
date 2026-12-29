package com.rachitratnammudaliar.kitchtally.domain

import java.time.LocalDate
import org.junit.Assert.*
import org.junit.Test

class InsightsTest {
    private val d = LocalDate.of(2026,12,29)
    @Test fun receiptDiscountDepositAndTotal() {
        val scan = Receipt.read("Viščiukų blauzdelės 11,94 A\n1,99 X 6 vnt.\nNukainojimas -6,60 A\nPET (depozitinis) 0,10 A\nJogurtas 1,04 A\nIš viso 6,48")
        assertEquals(listOf(534L,104L),scan.rows.map { it.paid })
        assertEquals(10L,scan.deposit)
        assertEquals(1,scan.skipped.size)
    }
    @Test fun unknownDiscountIsNotApplied() {
        val s = Receipt.read("Rice 1.99\nDiscount -4.00")
        assertEquals(199L,s.rows.single().paid)
        assertEquals(1,s.skipped.size)
    }
    @Test fun reportsSeparateStockAndSpending() {
        val events = listOf(Entry(EventType.BOUGHT,d,1000.0,180L),
            Entry(EventType.USED,d,500.0), Entry(EventType.SHARED,d,250.0),
            Entry(EventType.USED,d,250.0,thrown=true))
        val days = Insights.days(d,d.plusDays(1),listOf(events),listOf(Extra(d,100L,QuickTag.OTHER)))
        assertEquals(280L,days.first().spent)
        assertEquals(90L,days.first().eaten)
        assertEquals(45L,days.first().shared)
        assertEquals(45L,days.first().wasted)
        assertEquals(0L,days.last().spent)
        assertTrue(Insights.csv(days,"EUR").contains("EUR,1.8,1,2.8,0.9,0.45,0.45"))
    }
    @Test fun searchAndPortions() {
        assertTrue(Insights.matches("Chicken","Vištiena"))
        assertTrue(Insights.matches("Chicken","chikcen"))
        assertEquals(listOf(125.0,250.0,500.0),Insights.portions(emptyList(),500.0))
        assertEquals(90L,Insights.portion(listOf(Entry(EventType.BOUGHT,d,1000.0,180L)),500.0,d))
    }
    @Test fun expiryTracksSelectedBrand() {
        val a = Entry(EventType.BOUGHT,d,1.0,100L,brand="A",expiry=d.plusDays(2))
        val b = a.copy(brand="B",expiry=d.plusDays(4))
        val e = listOf(a,b,Entry(EventType.USED,d,1.0,brand="B"))
        assertEquals(d.plusDays(2),Expiry.next(e,1.0))
    }
    @Test fun multiPackPerPackVsLineTotal() {
        val items = listOf(VoiceItem(1L,"Chicken",QtyUnit.GRAM))
        assertEquals(Heard.Buy(1L,1000.0,178L),Voice.parse("bought 2 packets chicken 500 g each for 89 cents each",items))
        assertEquals(Heard.Buy(1L,1000.0,180L),Voice.parse("bought 2 packets chicken 500 g each for 1.80 euro",items))
    }
}
