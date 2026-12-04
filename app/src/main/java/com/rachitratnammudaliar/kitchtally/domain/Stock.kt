package com.rachitratnammudaliar.kitchtally.domain

import java.time.LocalDate
import kotlin.math.ceil

/**
 * Winter stock: how a bulk purchase (5 packets of pasta) is lasting.
 * "Packets" are counted in steps of the item, so 1 kg of rice per tap counts 5 kg as 5 packets.
 */
data class StockSummary(
    /** The day the stock was bought; counting starts here. */
    val startDay: LocalDate,
    /** Day 1 is the day you bought it. */
    val dayNumber: Long,
    val packets: Double,
    val finished: Double,
    val left: Double,
    /** What the purchase cost, in cents; null when no price was entered. */
    val totalMinor: Long?,
    /** About how many days one packet lasts, from the packets you have finished. Null until the first one. */
    val daysPerPacket: Double?,
    val costPerDayMinor: Long?,
    val runsOut: LocalDate?,
    /** Set once everything is finished: how many days the whole stock lasted. */
    val finishedAfterDays: Long?,
)

object Stock {
    /**
     * The stock from the latest purchase day: one counter for the whole stock (days since it was bought) plus
     * a measure per packet (each finished packet teaches how long one lasts). Null if it was never bought.
     * [left] is what is in stock now, in the item's own units; [step] is one packet.
     */
    fun summary(entries: List<Entry>, today: LocalDate, left: Double, step: Double): StockSummary? {
        val bought = entries.filter { it.type == EventType.BOUGHT && it.quantity > 0 }
        val start = bought.maxOfOrNull { it.date } ?: return null
        val unit = step.coerceAtLeast(0.001)
        val batch = bought.filter { it.date == start }
        val packets = batch.sumOf { it.quantity } / unit
        val total = if (batch.all { it.priceMinor != null }) batch.sumOf { it.priceMinor ?: 0L } else null

        val used = entries.filter { (it.type == EventType.USED || it.type == EventType.SHARED) && it.quantity > 0 && !it.date.isBefore(start) }
        val finished = used.sumOf { it.quantity } / unit
        val lastUse = used.maxOfOrNull { it.date }
        val leftPackets = (left / unit).coerceAtLeast(0.0)

        val perPacket = if (finished > 0 && lastUse != null) {
            ((lastUse.toEpochDay() - start.toEpochDay()).toDouble().coerceAtLeast(1.0) / finished).coerceAtLeast(1.0)
        } else null
        val costPerDay = if (total != null && perPacket != null && packets > 0) Math.round(total / packets / perPacket) else null
        val runsOut = if (perPacket != null && leftPackets > 0) today.plusDays(ceil(leftPackets * perPacket).toLong()) else null
        val doneAfter = if (leftPackets <= 1e-9 && finished > 0 && lastUse != null) lastUse.toEpochDay() - start.toEpochDay() + 1 else null

        return StockSummary(
            startDay = start,
            dayNumber = (today.toEpochDay() - start.toEpochDay() + 1).coerceAtLeast(1),
            packets = packets,
            finished = finished,
            left = leftPackets,
            totalMinor = total,
            daysPerPacket = perPacket,
            costPerDayMinor = costPerDay,
            runsOut = runsOut,
            finishedAfterDays = doneAfter,
        )
    }
}
