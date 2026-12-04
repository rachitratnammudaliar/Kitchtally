package com.rachitratnammudaliar.kitchtally.domain

/** One thing you plan to buy: what, how many, and what you expect it to cost in total (cents, 0 = no estimate). */
data class PlannedBuy(val name: String, val quantity: Double, val estimateMinor: Long, val stock: Boolean = false)

/** The plan list: "5 packets of pasta, about 10.00". Kept as text in the settings, one line per item. */
object PlanList {
    fun encode(list: List<PlannedBuy>): String =
        list.joinToString("\n") { "${it.name.replace('|', ' ').replace('\n', ' ')}|${it.quantity}|${it.estimateMinor}|${if (it.stock) 1 else 0}" }

    fun decode(text: String): List<PlannedBuy> = text.lines().mapNotNull { line ->
        val p = line.split('|')
        if (p.size < 3 || p[0].isBlank()) return@mapNotNull null
        PlannedBuy(p[0], p[1].toDoubleOrNull() ?: 1.0, p[2].toLongOrNull() ?: 0L, p.getOrNull(3) == "1")
    }

    fun totalMinor(list: List<PlannedBuy>): Long = list.sumOf { it.estimateMinor }

    /** Only the winter stock part, or only the everyday part. */
    fun totalMinor(list: List<PlannedBuy>, stock: Boolean): Long = list.filter { it.stock == stock }.sumOf { it.estimateMinor }
}
