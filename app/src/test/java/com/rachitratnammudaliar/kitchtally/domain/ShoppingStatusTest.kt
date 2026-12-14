package com.rachitratnammudaliar.kitchtally.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ShoppingStatusTest {
    @Test fun noSwitchesMeansAutomatic() {
        assertEquals(ShoppingStatus.AUTO, ShoppingStatus.of(false, false, false))
    }

    @Test fun refillMeansAddNow() {
        assertEquals(ShoppingStatus.ADD, ShoppingStatus.of(true, false, false))
    }

    @Test fun noNeedAgainWinsOverTheOthers() {
        assertEquals(ShoppingStatus.NEVER, ShoppingStatus.of(true, true, true))
        assertEquals(ShoppingStatus.UNSURE, ShoppingStatus.of(true, true, false))
    }

    @Test fun eachChoiceSetsOnlyItsOwnFlag() {
        assertTrue(ShoppingStatus.ADD.refillNeeded && !ShoppingStatus.ADD.unsure && !ShoppingStatus.ADD.noRebuy)
        assertTrue(ShoppingStatus.UNSURE.unsure && !ShoppingStatus.UNSURE.refillNeeded && !ShoppingStatus.UNSURE.noRebuy)
        assertTrue(ShoppingStatus.NEVER.noRebuy && !ShoppingStatus.NEVER.refillNeeded && !ShoppingStatus.NEVER.unsure)
        assertFalse(ShoppingStatus.AUTO.refillNeeded || ShoppingStatus.AUTO.unsure || ShoppingStatus.AUTO.noRebuy)
    }

    @Test fun roundTripsThroughFlags() {
        ShoppingStatus.entries.forEach {
            assertEquals(it, ShoppingStatus.of(it.refillNeeded, it.unsure, it.noRebuy))
        }
    }
}
