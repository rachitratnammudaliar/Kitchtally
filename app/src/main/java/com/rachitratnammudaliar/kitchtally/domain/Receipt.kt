package com.rachitratnammudaliar.kitchtally.domain

internal object Receipt {
    data class Row(val name: String, val paid: Long, val discount: Long = 0)
    data class Scan(val rows: List<Row>, val deposit: Long, val skipped: List<String>)
    private val price = Regex("""(?i)^(.+?)\s+(-?\d+[.,]\d{2})\s*(?:eur|€)?\s*[a-d]?\s*$""")
    fun read(text: String): Scan {
        var deposit = 0L
        val rows = mutableListOf<Row>()
        val skipped = mutableListOf<String>()
        var target = -1
        for (raw in text.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }) {
            if (Regex("""(?i)^(iš viso|viso|total|mokėti|suma|pvm|kortelė|grynieji)\b""").containsMatchIn(raw)) break
            if (Regex("""^\d+[.,]\d+\s*[xX×]\s*\d+""").containsMatchIn(raw)) {
                skipped += raw
                continue
            }
            val parts = price.matchEntire(raw)?.groupValues
            if (parts == null) { skipped += raw; target = -1; continue }
            val name = parts[1].trim()
            val cents = Money.parseToMinor(parts[2].removePrefix("-"))
            if (cents == null) { skipped += raw; target = -1; continue }
            if (parts[2].startsWith('-')) {
                val prior = rows.getOrNull(target)
                if (prior != null && cents <= prior.paid && Regex("(?i)nuolaida|nukainojimas|discount").containsMatchIn(name))
                    rows[target] = prior.copy(paid = prior.paid-cents, discount = prior.discount+cents)
                else skipped += raw
                target = -1
            } else if (Regex("(?i)depozit|užstat|deposit").containsMatchIn(name)) {
                deposit += cents
                target = -1
            } else {
                rows += Row(name,cents)
                target = rows.lastIndex
            }
        }
        return Scan(rows,deposit,skipped)
    }
}
