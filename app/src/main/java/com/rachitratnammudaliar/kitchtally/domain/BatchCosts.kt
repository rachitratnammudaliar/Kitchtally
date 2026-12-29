package com.rachitratnammudaliar.kitchtally.domain

import java.math.BigDecimal
import java.math.RoundingMode

/** Replay physical stock in purchase order. Week labels only affect reporting. */
internal class BatchCosts(entries: List<Entry>) {
    class Lot(val source: Entry, val value: Long?) {
        var left = source.quantity
        private var assigned = 0L
        val remaining get() = value?.minus(assigned)

        // Cumulative rounding preserves the last cent across repeated partial uses.
        fun take(q: Double): Long? {
            left = Qty.round(left - q)
            val cents = value ?: return null
            val next = BigDecimal.valueOf(cents)
                .multiply(BigDecimal.valueOf(Qty.round(source.quantity - left)))
                .divide(BigDecimal.valueOf(source.quantity), 0, RoundingMode.HALF_UP).toLong()
            val delta = next - assigned
            assigned = next
            return delta
        }
    }

    data class Use(val entry: Entry, val worth: Long?, val paid: Long)
    val uses = mutableListOf<Use>()
    val lots = mutableListOf<Lot>()
    val ordered = entries.sortedWith(compareBy<Entry>({ it.date }, { it.createdAt }, { if (it.id == 0L) Long.MAX_VALUE else it.id }))

    init {
        var previous: Entry? = null
        var deficit = 0.0
        for (e in ordered) {
            if (e.type == EventType.BOUGHT || (e.type == EventType.ADJUST && e.quantity > 0)) {
                if (e.quantity <= 0) continue
                val value = if (e.free) e.valueMinor ?: previous?.let { Pantry.priceFor(listOf(it), e.quantity) } else e.priceMinor
                if (!e.free && e.type == EventType.BOUGHT && e.priceMinor != null) previous = e
                val lot = Lot(e, value)
                if (deficit > 0) {
                    val offset = minOf(deficit, lot.left)
                    lot.take(offset)
                    deficit = Qty.round(deficit - offset)
                }
                if (lot.left > 0) lots.add(lot)
                continue
            }
            var need = if (e.type == EventType.ADJUST) -e.quantity else e.quantity
            var known = true
            var worth = 0L
            var paid = 0L
            fun consume(matchBrand: Boolean) {
                val iterator = lots.iterator()
                while (need > 0 && iterator.hasNext()) {
                    val lot = iterator.next()
                    if (matchBrand && !lot.source.brand.trim().equals(e.brand.trim(), true)) continue
                    val amount = minOf(need, lot.left)
                    val cost = lot.take(amount)
                    if (cost == null) known = false else {
                        worth += cost
                        if (!lot.source.free) paid += cost
                    }
                    need = Qty.round(need - amount)
                    if (lot.left <= 0) iterator.remove()
                }
            }
            if (e.brand.isNotBlank()) consume(true)
            if (need > 0) consume(false)
            if (need > 0) deficit = Qty.round(deficit + need)
            if (e.type != EventType.ADJUST) uses.add(Use(e, worth.takeIf { known && need <= 0 }, paid))
        }
    }

    fun remaining(): Long? = if (lots.any { it.remaining == null }) null else lots.sumOf { it.remaining ?: 0L }
}
