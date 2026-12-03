package com.rachitratnammudaliar.kitchtally.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MealRhythmTest {
    private val known = setOf(1L, 2L)

    @Test fun fourteenSlotsNamedInOrder() {
        assertEquals("Monday brunch", MealRhythm.name(0))
        assertEquals("Monday dinner", MealRhythm.name(1))
        assertEquals("Sunday dinner", MealRhythm.name(13))
    }

    @Test fun encodeAndDecodeRoundTrip() {
        val slots = MealRhythm.setDish(MealRhythm.empty(), 3, 2L)
        assertEquals(slots, MealRhythm.decode(MealRhythm.encode(slots)))
    }

    @Test fun decodeAlwaysGivesFourteenSlots() {
        assertEquals(14, MealRhythm.decode("").size)
        assertEquals(14, MealRhythm.decode("junk,1:50").size)
        assertEquals(50, MealRhythm.decode("1:50")[0].leftPercent)
    }

    @Test fun nextSlotWaitsUntilTheCurrentOneIsFinished() {
        var s = MealRhythm.setDish(MealRhythm.setDish(MealRhythm.empty(), 0, 1L), 1, 2L)
        assertEquals(0, MealRhythm.current(s, known))
        s = MealRhythm.setLeft(s, 1, 0, known) // the second slot is not its turn yet
        assertEquals(100, s[1].leftPercent)
        s = MealRhythm.setLeft(s, 0, 40, known)
        assertEquals(0, MealRhythm.current(s, known))
        s = MealRhythm.setLeft(s, 0, 0, known)
        assertEquals(1, MealRhythm.current(s, known))
    }

    @Test fun emptySlotsAreSkipped() {
        val s = MealRhythm.setDish(MealRhythm.empty(), 5, 1L)
        assertEquals(5, MealRhythm.current(s, known))
    }

    @Test fun deletedDishCountsAsEmpty() {
        val s = MealRhythm.setDish(MealRhythm.empty(), 0, 9L)
        assertNull(MealRhythm.current(s, known))
        assertFalse(MealRhythm.weekDone(s, known))
    }

    @Test fun weekIsDoneWhenEverythingPlannedIsFinishedAndRestartFillsItAgain() {
        var s = MealRhythm.setDish(MealRhythm.empty(), 0, 1L)
        s = MealRhythm.setLeft(s, 0, 0, known)
        assertTrue(MealRhythm.weekDone(s, known))
        s = MealRhythm.restart(s)
        assertEquals(100, s[0].leftPercent)
        assertFalse(MealRhythm.weekDone(s, known))
    }
}
