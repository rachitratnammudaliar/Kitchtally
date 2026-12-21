package com.rachitratnammudaliar.kitchtally.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

class KitsTest {
    private val d = LocalDate.of(2026, 12, 21)

    @Test fun twoBrandsEachWithItsOwnCountAndPrice() {
        val e = listOf(
            Entry(EventType.BOUGHT, d.minusDays(5), 5.0, 225, brand = "Yippee", createdAt = 1),
            Entry(EventType.BOUGHT, d.minusDays(2), 4.0, 360, brand = "Maggi", createdAt = 2),
            Entry(EventType.USED, d, 1.0, brand = "Maggi", createdAt = 3),
            Entry(EventType.USED, d, 2.0, createdAt = 4),
        )
        assertEquals(listOf(BrandStock("Yippee", 3.0, 45), BrandStock("Maggi", 3.0, 90)), Brands.stock(e))
        assertEquals(405L, Brands.worthMinor(e))
        assertEquals(listOf("Yippee", "Maggi"), Brands.names(e))
    }

    @Test fun usingMoreOfABrandThanIsLeftTakesFromTheRest() {
        val e = listOf(
            Entry(EventType.BOUGHT, d.minusDays(5), 1.0, 45, brand = "Yippee", createdAt = 1),
            Entry(EventType.BOUGHT, d.minusDays(2), 2.0, 180, brand = "Maggi", createdAt = 2),
            Entry(EventType.USED, d, 2.0, brand = "Yippee", createdAt = 3),
        )
        assertEquals(listOf(BrandStock("Maggi", 1.0, 90)), Brands.stock(e))
    }

    @Test fun noBrandsMeansNoBreakdown() {
        val e = listOf(Entry(EventType.BOUGHT, d, 2.0, 100))
        assertEquals(emptyList<BrandStock>(), Brands.stock(e))
        assertNull(Brands.worthMinor(e))
    }

    @Test fun pastedKit() {
        val lines = BulkAdd.parse(
            """
            Paracetamol, 20 tablets, 2.50, 03/2027
            - Ibuprofen; 10 tablets
            2. Plasters, 1 box, €3.20
            Cough syrup, 200 ml
            Vitamin D | 60 | 6,99 | 2027-08
            
            """.trimIndent(),
        )
        assertEquals(5, lines.size)
        assertEquals(BulkLine("Paracetamol", 20.0, QtyUnit.PIECE, 250, LocalDate.of(2027, 3, 31)), lines[0])
        assertEquals(BulkLine("Ibuprofen", 10.0, QtyUnit.PIECE, null, null), lines[1])
        assertEquals(BulkLine("Plasters", 1.0, QtyUnit.PACKET, 320, null), lines[2])
        assertEquals(QtyUnit.ML, lines[3].unit)
        assertEquals(200.0, lines[3].amount, 0.0)
        assertEquals(BulkLine("Vitamin D", 60.0, QtyUnit.PIECE, 699, LocalDate.of(2027, 8, 31)), lines[4])
    }

    @Test fun justNames() = assertEquals(listOf("Bandages", "Thermometer"), BulkAdd.parse("bandages\nthermometer").map { it.name })

    @Test fun homeOrder() {
        assertEquals(-1, HomeOrder.front(emptyList()))
        assertEquals(-4, HomeOrder.front(listOf(0, -3, 2)))
        assertEquals(3, HomeOrder.end(listOf(0, -3, 2)))
        assertEquals(1, HomeOrder.end(emptyList()))
    }
}
