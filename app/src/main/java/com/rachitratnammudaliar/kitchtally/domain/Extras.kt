package com.rachitratnammudaliar.kitchtally.domain

import java.time.LocalDate

/** What a quick log was: food that isn't a pantry item. */
enum class QuickTag(val emoji: String, val label: String) {
    EATING_OUT("🍽️", "Eating out"),
    SNACK("🍫", "Snack"),
    TREAT("🍰", "Treat"),
    OTHER("🧾", "Other");

    companion object {
        fun fromName(name: String): QuickTag = entries.firstOrNull { it.name == name } ?: OTHER
    }
}

/** One quick log, as the week numbers see it. */
data class Extra(val day: LocalDate, val amountMinor: Long?, val tag: QuickTag, val note: String = "")

object Extras {
    /** Quick logs from [from] to [to], both included. */
    fun between(extras: List<Extra>, from: LocalDate, to: LocalDate): List<Extra> =
        extras.filter { !it.day.isBefore(from) && !it.day.isAfter(to) }

    fun totalMinor(extras: List<Extra>): Long = extras.sumOf { it.amountMinor ?: 0L }

    /** "Kebab after class", or the tag's name when no note was typed. */
    fun title(extra: Extra): String = extra.note.ifBlank { extra.tag.label }
}

/** What you have at home and what it's worth. */
object Inventory {
    /**
     * What [stock] of an item is worth at the average price you paid per unit, or null if no purchase had a price.
     * 2 packets left of 3 bought for €3 = €2.
     */
    fun worthMinor(entries: List<Entry>, stock: Double): Long? {
        if (stock <= 0) return 0L
        // What you paid, or for free things what they're worth.
        val paid = entries.filter { it.type == EventType.BOUGHT && it.quantity > 0 && worthOf(it) != null }
        val qty = paid.sumOf { it.quantity }
        if (qty <= 0) return null
        val total = paid.sumOf { worthOf(it) ?: 0L }
        return Math.round(stock * total / qty)
    }

    private fun worthOf(e: Entry): Long? = e.priceMinor ?: if (e.free) e.valueMinor else null

    /** What everything you got for free was worth when you got it (as you guessed it). */
    fun freeMinor(entriesByItem: Map<Long, List<Entry>>): Long =
        entriesByItem.values.sumOf { list -> list.filter { it.type == EventType.BOUGHT && it.free }.sumOf { it.valueMinor ?: 0L } }

    fun freeCount(entriesByItem: Map<Long, List<Entry>>): Int =
        entriesByItem.values.sumOf { list -> list.count { it.type == EventType.BOUGHT && it.free } }

    data class Line(val itemId: Long, val category: String, val worthMinor: Long?, val long: Boolean, val low: Boolean)

    data class Summary(val totalMinor: Long, val longMinor: Long, val everydayMinor: Long, val count: Int, val unpriced: Int)

    fun summary(lines: List<Line>): Summary = Summary(
        totalMinor = lines.sumOf { it.worthMinor ?: 0L },
        longMinor = lines.filter { it.long }.sumOf { it.worthMinor ?: 0L },
        everydayMinor = lines.filter { !it.long }.sumOf { it.worthMinor ?: 0L },
        count = lines.size,
        unpriced = lines.count { it.worthMinor == null },
    )

    /** Categories with the most money in them first. */
    fun byCategory(lines: List<Line>): List<Pair<String, List<Line>>> =
        lines.groupBy { it.category }.entries
            .sortedByDescending { (_, l) -> l.sumOf { it.worthMinor ?: 0L } }
            .map { (c, l) -> c to l.sortedByDescending { it.worthMinor ?: -1L } }
}

/** One thing thrown away: what, how much, roughly what it was worth, and why. */
data class Thrown(val itemId: Long, val entryId: Long, val date: LocalDate, val quantity: Double, val valueMinor: Long?, val reason: String)

/** Food and things thrown away (expired, went bad), kept apart from what you used. */
object Waste {
    val reasons = listOf("Expired", "Went bad", "Spilled or broke", "Other")

    fun between(entriesByItem: Map<Long, List<Entry>>, from: LocalDate, to: LocalDate): List<Thrown> =
        entriesByItem.flatMap { (id, entries) ->
            entries.filter { it.thrown && !it.date.isBefore(from) && !it.date.isAfter(to) }.map { e ->
                // Worth at the average you paid (or what free things were worth).
                Thrown(id, e.id, e.date, e.quantity, Inventory.worthMinor(entries, e.quantity), e.reason)
            }
        }.sortedByDescending { it.date }

    fun totalMinor(lines: List<Thrown>): Long = lines.sumOf { it.valueMinor ?: 0L }
}
