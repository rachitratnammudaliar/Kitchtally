package com.rachitratnammudaliar.kitchtally.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class KindsTest {
    @Test fun groups() {
        assertEquals(Kinds.FOOD, Kinds.of("Dairy & eggs"))
        assertEquals(Kinds.FOOD, Kinds.of("Stock"))
        assertEquals(Kinds.FOOD, Kinds.of("Spices"))
        assertEquals(Kinds.MEDICAL, Kinds.of("Health"))
        assertEquals(Kinds.HOUSEHOLD, Kinds.of("Household"))
        assertEquals(Kinds.CARE, Kinds.of("personal care"))
        assertEquals(Kinds.OTHER, Kinds.of("Other"))
        assertEquals(Kinds.MEDICAL, Kinds.of("Health And Fitness"))
        assertEquals(Kinds.MEDICAL, Kinds.of("Vitamins"))
        assertEquals(Kinds.FOOD, Kinds.of("Sauces & spreads"))
        assertEquals(Kinds.FOOD, Kinds.of("Meat & protein"))
    }
}
