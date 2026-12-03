package com.rachitratnammudaliar.kitchtally.domain

/**
 * One of the 14 meal slots in a week (Monday brunch, Monday dinner ... Sunday dinner).
 * [dishId] 0 means empty. [leftPercent] is how much of the cooked dish is left, 100 down to 0.
 */
data class RhythmSlot(val dishId: Long = 0L, val leftPercent: Int = 100)

/**
 * The meal rhythm: 14 slots in order. The plan follows what you eat, not the calendar:
 * you are on the first slot whose dish still has some left, and the next slot waits until it reaches 0.
 */
object MealRhythm {
    const val SLOTS = 14

    private val days = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

    fun dayName(slot: Int): String = days[(slot / 2).coerceIn(0, 6)]

    fun mealName(slot: Int): String = if (slot % 2 == 0) "Brunch" else "Dinner"

    fun name(slot: Int): String = "${dayName(slot)} ${mealName(slot).lowercase()}"

    fun empty(): List<RhythmSlot> = List(SLOTS) { RhythmSlot() }

    fun encode(slots: List<RhythmSlot>): String = slots.take(SLOTS).joinToString(",") { "${it.dishId}:${it.leftPercent.coerceIn(0, 100)}" }

    /** Always 14 slots; anything missing or unreadable is an empty slot. */
    fun decode(text: String): List<RhythmSlot> {
        val parts = text.split(',')
        return List(SLOTS) { i ->
            val bits = parts.getOrNull(i)?.split(':').orEmpty()
            val id = bits.getOrNull(0)?.toLongOrNull() ?: 0L
            val left = bits.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 100) ?: 100
            if (id <= 0L) RhythmSlot() else RhythmSlot(id, left)
        }
    }

    private fun usable(slot: RhythmSlot, known: Set<Long>) = slot.dishId != 0L && slot.dishId in known

    /** The slot you are on: the first one with a dish that still has some left. Null when nothing is planned or all is finished. */
    fun current(slots: List<RhythmSlot>, known: Set<Long>): Int? =
        slots.indexOfFirst { usable(it, known) && it.leftPercent > 0 }.takeIf { it >= 0 }

    fun isFinished(slot: RhythmSlot, known: Set<Long>): Boolean = usable(slot, known) && slot.leftPercent == 0

    /** Every planned slot is finished, and at least one was planned. */
    fun weekDone(slots: List<RhythmSlot>, known: Set<Long>): Boolean =
        slots.any { usable(it, known) } && current(slots, known) == null

    /** Puts a dish in a slot (a full dish), or empties it when [dishId] is 0. */
    fun setDish(slots: List<RhythmSlot>, index: Int, dishId: Long): List<RhythmSlot> =
        slots.mapIndexed { i, s -> if (i == index) RhythmSlot(dishId.coerceAtLeast(0L), 100) else s }

    /** Sets how much is left. Only the slot you are on can change; the rest wait their turn. */
    fun setLeft(slots: List<RhythmSlot>, index: Int, percent: Int, known: Set<Long>): List<RhythmSlot> {
        if (current(slots, known) != index) return slots
        return slots.mapIndexed { i, s -> if (i == index) s.copy(leftPercent = percent.coerceIn(0, 100)) else s }
    }

    /** A new week: the same dishes, all full again. */
    fun restart(slots: List<RhythmSlot>): List<RhythmSlot> = slots.map { if (it.dishId == 0L) it else it.copy(leftPercent = 100) }
}
