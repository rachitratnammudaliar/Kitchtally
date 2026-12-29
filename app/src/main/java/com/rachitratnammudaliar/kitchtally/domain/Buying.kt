package com.rachitratnammudaliar.kitchtally.domain

import java.time.LocalDate

/** Product barcodes: EAN-13, EAN-8, UPC-A and GTIN-14, checked and stored the same way. */
object Barcodes {
    sealed class Read {
        /** A normal product code, ready to link to an item. */
        data class Product(val code: String) : Read()

        /** A shop's own weighing label (loose fruit, cheese counter). It changes every time, so it can't be linked. */
        object Weighed : Read()

        /** Not a product barcode (a QR code, a damaged scan). */
        object NotProduct : Read()
    }

    fun read(raw: String?): Read {
        val digits = raw?.trim()?.filter { !it.isWhitespace() } ?: return Read.NotProduct
        if (digits.isEmpty() || !digits.all { it.isDigit() } || digits.length !in setOf(8, 12, 13, 14)) return Read.NotProduct
        if (!checkDigitOk(digits)) return Read.NotProduct
        // UPC-A is EAN-13 with a leading 0: store both the same way so one product never gets two codes.
        val code = when (digits.length) {
            12 -> "0$digits"
            14 -> if (digits.startsWith("0")) digits.drop(1) else digits
            else -> digits
        }
        if (code.length == 13 && (code.startsWith("2") || code.startsWith("02"))) return Read.Weighed
        return Read.Product(code)
    }

    /** The GS1 check: digits from the right (before the check digit) weighted 3, 1, 3, 1... */
    internal fun checkDigitOk(digits: String): Boolean {
        val body = digits.dropLast(1)
        var sum = 0
        body.reversed().forEachIndexed { i, c -> sum += (c - '0') * if (i % 2 == 0) 3 else 1 }
        return (10 - sum % 10) % 10 == digits.last() - '0'
    }
}

/** The things you buy most, for one-tap choices when logging a purchase. */
object UsualBuys {
    fun ids(entriesByItem: Map<Long, List<Entry>>, today: LocalDate, limit: Int = 8, days: Long = 120): List<Long> {
        val from = today.minusDays(days)
        return entriesByItem.mapNotNull { (id, entries) ->
            val bought = entries.filter { it.type == EventType.BOUGHT && !it.free && !it.date.isBefore(from) && !it.date.isAfter(today) }
            if (bought.isEmpty()) null else Triple(id, bought.size, bought.maxOf { it.date })
        }
            .sortedWith(compareByDescending<Triple<Long, Int, LocalDate>> { it.second }.thenByDescending { it.third })
            .take(limit)
            .map { it.first }
    }
}

/** One line of a shop trip: what, how much, what it cost. */
/** One line of a shop trip. On a free trip, [priceMinor] is what it's worth, not what was paid. */
data class TripLine(val itemId: Long, val amount: Double, val priceMinor: Long?, val onSale: Boolean = false, val brand: String = "")

object Trip {
    fun totalMinor(lines: List<TripLine>): Long = lines.sumOf { it.priceMinor ?: 0L }

    /** Receipt total minus what was entered: 0 = they match; positive = something missing or a price too low. */
    fun differenceMinor(lines: List<TripLine>, receiptMinor: Long): Long = receiptMinor - totalMinor(lines)

    /** Adding the same item twice in one trip adds up into one line. */
    fun add(lines: List<TripLine>, line: TripLine): List<TripLine> {
        val i = lines.indexOfFirst { it.itemId == line.itemId &&
            it.brand.trim().equals(line.brand.trim(), ignoreCase = true) &&
            (it.priceMinor == null) == (line.priceMinor == null) }
        if (i < 0) return lines + line
        val old = lines[i]
        val price = if (old.priceMinor == null && line.priceMinor == null) null else (old.priceMinor ?: 0L) + (line.priceMinor ?: 0L)
        return lines.toMutableList().also { it[i] = TripLine(old.itemId, Qty.round(old.amount + line.amount), price, old.onSale || line.onSale, old.brand) }
    }
}

/** What's left of the weekly budget after the things ticked on To buy. */
object BudgetCheck {
    data class Left(val tickedMinor: Long, val leftMinor: Long?)

    fun after(budgetMinor: Long, spentMinor: Long, tickedMinor: Long): Left =
        Left(tickedMinor, if (budgetMinor > 0) budgetMinor - spentMinor - tickedMinor else null)
}
