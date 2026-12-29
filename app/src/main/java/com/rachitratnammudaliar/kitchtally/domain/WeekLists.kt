package com.rachitratnammudaliar.kitchtally.domain

import java.time.LocalDate

/**
 * The two lists on Weekly: what you bought this week and what you consumed, each with what it was worth.
 * Every item counts, long-lasting ones too. Thrown-away things are not "consumed"; they have their own list.
 */
object WeekLists {
    /** One purchase. [paidMinor] is money spent (null if no price, or free); [worthMinor] is the price, or the guessed worth if free. */
    data class Bought(
        val entryId: Long,
        val itemId: Long,
        val date: LocalDate,
        val quantity: Double,
        val paidMinor: Long?,
        val worthMinor: Long?,
        val free: Boolean,
        val brand: String,
    )

    /** What was consumed of one item this week, and what that was worth at the average price per unit. Null worth = never priced. */
    data class Used(val itemId: Long, val quantity: Double, val shared: Double, val times: Int, val worthMinor: Long?)

    data class Summary(
        val bought: List<Bought>,
        val used: List<Used>,
        /** Money actually paid for the purchases (free ones are 0). */
        val paidMinor: Long,
        /** What the purchases are worth, free ones at their guessed worth. */
        val boughtWorthMinor: Long,
        /** What the things you consumed were worth. */
        val usedWorthMinor: Long,
        /** Items used that have no price yet, so their worth isn't in [usedWorthMinor]. */
        val usedUnpriced: Int,
    )

    /**
     * The week starting on [start]. When [freshFrom] ("Start new week") falls inside it, only that day and later count.
     * Entries marked uncounted (logged before "Start new week" on the same day) are left out.
     */
    fun of(start: LocalDate, entriesByItem: Map<Long, List<Entry>>, freshFrom: LocalDate? = null): Summary {
        val end = start.plusDays(6)
        val from = if (freshFrom != null && !freshFrom.isBefore(start) && !freshFrom.isAfter(end)) freshFrom else start
        fun inWeek(e: Entry) = !e.uncounted && !e.weekDate.isBefore(from) && !e.weekDate.isAfter(end)

        val bought = entriesByItem.flatMap { (id, entries) ->
            entries.filter { it.type == EventType.BOUGHT && inWeek(it) }.map { e ->
                Bought(
                    entryId = e.id, itemId = id, date = e.weekDate, quantity = e.quantity,
                    paidMinor = if (e.free) null else e.priceMinor,
                    worthMinor = if (e.free) e.valueMinor else e.priceMinor,
                    free = e.free, brand = e.brand,
                )
            }
        }.sortedWith(compareByDescending<Bought> { it.date }.thenByDescending { it.entryId })

        val used = entriesByItem.mapNotNull { (id, entries) ->
            val uses = entries.filter { (it.type == EventType.USED || it.type == EventType.SHARED) && !it.thrown && inWeek(it) }
            val quantity = uses.sumOf { it.quantity }
            if (quantity <= 0.0) return@mapNotNull null
            val shared = uses.filter { it.type == EventType.SHARED }.sumOf { it.quantity }
            Used(id, Qty.round(quantity), Qty.round(shared), uses.size, BatchCosts(entries).uses
                .filter { !it.entry.thrown && inWeek(it.entry) }
                .let { rows -> if (rows.any { it.worth == null }) null else rows.sumOf { it.worth ?: 0L } })
        }.sortedWith(compareByDescending<Used> { it.worthMinor ?: -1L }.thenByDescending { it.quantity })

        return Summary(
            bought = bought,
            used = used,
            paidMinor = bought.sumOf { it.paidMinor ?: 0L },
            boughtWorthMinor = bought.sumOf { it.worthMinor ?: 0L },
            usedWorthMinor = used.sumOf { it.worthMinor ?: 0L },
            usedUnpriced = used.count { it.worthMinor == null },
        )
    }

    /** "+€2.10 vs last week", "−€0.40 vs last week", "Same as last week". Null when last week had nothing. */
    fun compare(now: Long, last: Long, format: (Long) -> String): String? = when {
        last == 0L && now == 0L -> null
        last == 0L -> null
        now == last -> "Same as last week"
        now > last -> "↑ ${format(now - last)} vs last week"
        else -> "↓ ${format(last - now)} vs last week"
    }
}
