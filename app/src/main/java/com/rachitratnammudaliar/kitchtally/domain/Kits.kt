package com.rachitratnammudaliar.kitchtally.domain

import java.time.LocalDate
import java.time.YearMonth

/** One brand or type inside an item: what's left of it and what one unit cost. */
data class BrandStock(val brand: String, val left: Double, val unitPriceMinor: Long?)

/**
 * Brands inside one item (Yippee and Maggi noodles). Each purchase can name a brand; each use can say which.
 * A use that doesn't say takes from the oldest purchase first.
 */
object Brands {
    fun names(entries: List<Entry>): List<String> =
        entries.filter { it.type == EventType.BOUGHT && it.brand.isNotBlank() }.map { it.brand.trim() }.distinctBy { it.lowercase() }

    fun stock(entries: List<Entry>): List<BrandStock> {
        val bought = entries.filter { it.type == EventType.BOUGHT && it.quantity > 0 }.sortedWith(compareBy({ it.date }, { it.createdAt }))
        if (bought.none { it.brand.isNotBlank() }) return emptyList()
        // What's left of each purchase, oldest first.
        val left = bought.map { it.quantity }.toMutableList()
        fun take(amount: Double, brand: String?) {
            var rest = amount
            for (i in bought.indices) {
                if (rest <= 0) break
                if (brand != null && !bought[i].brand.trim().equals(brand.trim(), ignoreCase = true)) continue
                val t = minOf(rest, left[i]); left[i] -= t; rest -= t
            }
            if (rest > 0 && brand != null) take(rest, null)
        }
        entries.filter { it.type != EventType.BOUGHT }.sortedWith(compareBy({ it.date }, { it.createdAt })).forEach { e ->
            when {
                e.type == EventType.ADJUST && e.quantity < 0 -> take(-e.quantity, null)
                e.type == EventType.ADJUST -> Unit
                else -> take(e.quantity, e.brand.ifBlank { null })
            }
        }
        return bought.indices.groupBy { bought[it].brand.trim().ifBlank { "Other" }.lowercase() }.map { (_, idx) ->
            val priced = idx.filter { bought[it].priceMinor != null || (bought[it].free && bought[it].valueMinor != null) }
            val qty = priced.sumOf { bought[it].quantity }
            val total = priced.sumOf { bought[it].priceMinor ?: bought[it].valueMinor ?: 0L }
            BrandStock(bought[idx.first()].brand.trim().ifBlank { "Other" }, Qty.round(idx.sumOf { left[it] }.coerceAtLeast(0.0)), if (qty > 0) Math.round(total / qty) else null)
        }.filter { it.left > 0 }
    }

    /** Worth of what's left, each brand at its own price; null if brands aren't used or nothing has a price. */
    fun worthMinor(entries: List<Entry>): Long? {
        val s = stock(entries)
        if (s.isEmpty() || s.all { it.unitPriceMinor == null }) return null
        return s.sumOf { b -> Math.round(b.left * (b.unitPriceMinor ?: 0L)) }
    }
}

/** One line pasted into Add many: "Paracetamol, 20 tablets, 2.50, 03/2027". */
data class BulkLine(val name: String, val amount: Double, val unit: QtyUnit, val priceMinor: Long?, val expiry: LocalDate?)

object BulkAdd {
    /** Each line: name, then optional amount (with a unit word), price and best-before (MM/YYYY or DD.MM.YYYY), in any order after the name. */
    fun parse(text: String): List<BulkLine> = text.lines().mapNotNull { raw ->
        val line = raw.trim().trimStart('-', '•', '*', ' ').replace(Regex("^\\d+[.)]\\s+"), "")
        if (line.isBlank()) return@mapNotNull null
        // Split on the line's own separator, so "6,99" stays one price when the line uses | or ;.
        val sep = when { '|' in line -> "|"; '\t' in line -> "\t"; ';' in line -> ";"; else -> "," }
        val parts = line.split(sep).map { it.trim() }.filter { it.isNotBlank() }
        val name = parts.first().trim().take(40)
        if (name.isEmpty() || name.all { it.isDigit() }) return@mapNotNull null
        var amount = 1.0
        var unit = QtyUnit.PIECE
        var price: Long? = null
        var expiry: LocalDate? = null
        parts.drop(1).forEach { p ->
            val t = p.trim().lowercase()
            val date = date(t)
            when {
                date != null -> expiry = date
                t.contains("€") || t.contains("eur") || t.matches(Regex("\\d+[.,]\\d{2}")) ->
                    price = Money.parseToMinor(t.replace("€", "").replace("euros", "").replace("euro", "").replace("eur", "").trim().replace(',', '.'))
                else -> amountSet(t)?.let { (a, u) -> amount = a; unit = u }
            }
        }
        BulkLine(name.replaceFirstChar { it.uppercase() }, amount, unit, price, expiry)
    }

    private fun amountSet(t: String): Pair<Double, QtyUnit>? {
        val m = Regex("^(\\d+(?:[.,]\\d+)?)\\s*([a-z%]*)").find(t) ?: return null
        val n = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
        val u = when (m.groupValues[2]) {
            "g", "gr", "gram", "grams" -> QtyUnit.GRAM
            "kg", "kilo", "kilos" -> QtyUnit.KG
            "ml" -> QtyUnit.ML
            "l", "litre", "litres", "liter", "liters" -> QtyUnit.LITRE
            "pack", "packs", "packet", "packets", "box", "boxes", "strip", "strips", "bottle", "bottles", "tube", "tubes" -> QtyUnit.PACKET
            else -> QtyUnit.PIECE
        }
        return n to u
    }

    private fun date(t: String): LocalDate? {
        Regex("^(\\d{1,2})[./-](\\d{4})$").find(t)?.let { m ->
            return runCatching { YearMonth.of(m.groupValues[2].toInt(), m.groupValues[1].toInt()).atEndOfMonth() }.getOrNull()
        }
        Regex("^(\\d{1,2})[./-](\\d{1,2})[./-](\\d{4})$").find(t)?.let { m ->
            return runCatching { LocalDate.of(m.groupValues[3].toInt(), m.groupValues[2].toInt(), m.groupValues[1].toInt()) }.getOrNull()
        }
        Regex("^(\\d{4})-(\\d{1,2})(?:-(\\d{1,2}))?$").find(t)?.let { m ->
            return runCatching {
                val ym = YearMonth.of(m.groupValues[1].toInt(), m.groupValues[2].toInt())
                if (m.groupValues[3].isEmpty()) ym.atEndOfMonth() else ym.atDay(m.groupValues[3].toInt())
            }.getOrNull()
        }
        return null
    }
}

/** Your own order on the home screen: front first, then the usual order, then the end. */
object HomeOrder {
    fun front(orders: Collection<Int>): Int = minOf(0, orders.minOrNull() ?: 0) - 1
    fun end(orders: Collection<Int>): Int = maxOf(0, orders.maxOrNull() ?: 0) + 1
}
