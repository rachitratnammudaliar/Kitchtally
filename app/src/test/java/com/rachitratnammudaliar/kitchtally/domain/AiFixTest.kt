package com.rachitratnammudaliar.kitchtally.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiFixTest {
    private val names = listOf("Toothpaste", "Vitamin D3 Pills", "Greeen Peas", "Creatine", "Medicine Kit", "Body Wash", "Body Lotion")

    @Test fun readsEveryKind() {
        val text = """
            Here are your fixes:
            ```
            SET Toothpaste = 1
            USED Vitamin D3 Pills = 15
            RENAME Greeen Peas = Green Peas
            CATEGORY Green Peas = Vegetables
            CATEGORY "Creatine" = Health
            ADD TO KIT Medicine kit = Saridon, 4 tablets, 03/2027
            ADD TO KIT Medicine kit = Paracetamol Cal 500, 9 tablets
            KIT VALUE Medicine kit = 65.00
            DELETE Medicine Kit
            HIDE Body Wash
            ```
        """.trimIndent()
        val steps = AiFix.plan(text, names, emptyList())
        assertEquals(10, steps.size)
        assertTrue(steps.joinToString { it.problem.orEmpty() }, steps.all { it.ok })
        assertEquals(AiFix.Command.SetAmount("Toothpaste", 1.0), steps[0].command)
        assertEquals("Green Peas", steps[3].item)
        val add = steps[5].command as AiFix.Command.AddToKit
        assertEquals("Saridon", add.line.name); assertEquals(4.0, add.line.amount, 0.0)
        assertEquals(6500L, (steps[7].command as AiFix.Command.KitValue).minor)
        assertTrue(steps[8].risky)
    }

    @Test fun nameProblemsAreShownNotGuessed() {
        val steps = AiFix.plan("SET Body = 1\nSET Milk = 2\nUSED Creatine = -3\nKIT VALUE Nothing = 5", names, emptyList())
        assertTrue(steps[0].problem!!.contains("matches 2"))
        assertTrue(steps[1].problem!!.contains("No item"))
        assertEquals("Not understood", steps[2].problem)
        assertFalse(steps[3].ok)
    }

    @Test fun partNameFindsTheOnlyMatch() {
        val s = AiFix.plan("USED vitamin d3 = 2\nSET toothpaste = 0.5", names, emptyList())
        assertEquals("Vitamin D3 Pills", s[0].item); assertEquals("Toothpaste", s[1].item)
    }

    @Test fun deleteThenSameNameFails() {
        val s = AiFix.plan("DELETE Creatine\nSET Creatine = 1", names, emptyList())
        assertTrue(s[0].ok); assertFalse(s[1].ok)
    }
}
