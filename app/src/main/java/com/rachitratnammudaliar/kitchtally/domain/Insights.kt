package com.rachitratnammudaliar.kitchtally.domain

import java.time.LocalDate
import java.text.Normalizer

internal object Insights {
    data class Day(val date: LocalDate, var paid: Long = 0, var outside: Long = 0,
        var eaten: Long = 0, var shared: Long = 0, var wasted: Long = 0, var gifts: Long = 0,
        var unknown: Int = 0) {
        val spent get() = paid + outside
    }

    fun days(start: LocalDate, end: LocalDate, groups: Collection<List<Entry>>, extras: List<Extra>): List<Day> {
        require(end >= start && end <= start.plusDays(365))
        val days = (0..(end.toEpochDay() - start.toEpochDay())).map { Day(start.plusDays(it)) }
        fun day(d: LocalDate) = days.getOrNull((d.toEpochDay() - start.toEpochDay()).toInt())
        for (events in groups) {
            for (e in events) {
                if (e.type != EventType.BOUGHT || e.uncounted) continue
                val row = day(e.weekDate) ?: continue
                if (e.free) row.gifts += e.valueMinor ?: 0L
                else if (e.priceMinor == null) row.unknown++ else row.paid += e.priceMinor
            }
            for (use in BatchCosts(events).uses) {
                val e = use.entry
                if (e.uncounted) continue
                val row = day(e.date) ?: continue
                val value = use.worth
                when {
                    value == null -> row.unknown++
                    e.thrown -> row.wasted += value
                    e.type == EventType.SHARED -> row.shared += value
                    else -> row.eaten += value
                }
            }
        }
        for (extra in extras) {
            val row = day(extra.day) ?: continue
            if (extra.amountMinor == null) row.unknown++ else row.outside += extra.amountMinor
        }
        return days
    }

    fun csv(days: List<Day>, currency: String): String = buildString {
        appendLine("Date,Currency,Groceries,Quick logs,Total spent,Personal use,Shared,Waste,Gift value,Unpriced entries")
        for (d in days) {
            val values = listOf(d.paid,d.outside,d.spent,d.eaten,d.shared,d.wasted,d.gifts)
            appendLine("${d.date},${currency.filter { it.isLetter() }},${values.joinToString(",") { Money.minorToInput(it) }},${d.unknown}")
        }
    }

    fun portion(entries: List<Entry>, amount: Double, day: LocalDate, brand: String = ""): Long? {
        if (amount <= 0) return null
        val preview = Entry(EventType.USED, day, amount, createdAt = Long.MAX_VALUE, brand = brand)
        return BatchCosts(entries + preview).uses.firstOrNull { it.entry === preview }?.worth
    }

    fun portions(entries: List<Entry>, stock: Double): List<Double> {
        if (stock <= 0) return emptyList()
        val recent = entries.filter { it.type == EventType.USED && !it.thrown && it.quantity in 0.001..stock }
            .sortedByDescending { it.createdAt }.groupingBy { it.quantity }.eachCount().maxByOrNull { it.value }?.key
        return (listOfNotNull(recent) + listOf(stock / 4, stock / 2, stock)).map { Qty.round(it) }.filter { it > 0 }.distinct()
    }

    private val aliases = mapOf("vistien" to "chicken", "visciuk" to "chicken", "pienas" to "milk",
        "kiausin" to "egg", "bulv" to "potato", "makaron" to "pasta", "ryziai" to "rice",
        "jogurt" to "yogurt", "duona" to "bread", "batonas" to "bread", "sviest" to "butter")
    private fun norm(s: String) = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        .replace(Regex("\\p{M}+"), "").trim()
    fun matches(name: String, query: String): Boolean {
        val n = norm(name)
        val q = norm(query)
        if (q in n) return true
        if (aliases.any { (lt,en) -> (lt in q && en in n) || (en in q && lt in n) }) return true
        if (q.length < 4) return false
        return n.split(' ').any { word ->
            val diff = word.length - q.length
            if (kotlin.math.abs(diff) > 1) false else {
                val i = word.commonPrefixWith(q).length
                when {
                    diff > 0 -> word.removeRange(i,i+1) == q
                    diff < 0 -> q.removeRange(i,i+1) == word
                    else -> word.drop(i+1) == q.drop(i+1) ||
                        (i+1 < q.length && word[i] == q[i+1] && word[i+1] == q[i] && word.drop(i+2) == q.drop(i+2))
                }
            }
        }
    }
}
