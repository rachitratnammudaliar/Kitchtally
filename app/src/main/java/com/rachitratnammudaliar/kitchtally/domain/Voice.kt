package com.rachitratnammudaliar.kitchtally.domain

import java.math.BigDecimal
import java.math.RoundingMode

/** What a spoken or typed sentence asks the app to log. Always shown to you before anything is saved. */
sealed class Heard {
    /** Used (or shared) some of a pantry item. [amount] is in the item's unit; null means one tap's worth. */
    data class Use(val itemId: Long, val amount: Double?, val shared: Boolean = false) : Heard()

    /** Bought a pantry item. */
    data class Buy(val itemId: Long, val amount: Double?, val priceMinor: Long?, val free: Boolean = false) : Heard()

    /** Thrown away (expired, went bad). [amount] null = all that's left. */
    data class Throw(val itemId: Long, val amount: Double?, val reason: String) : Heard()

    /** Something that isn't a pantry item: a meal outside, a snack. */
    data class Quick(val priceMinor: Long?, val tag: QuickTag, val note: String) : Heard()
}

/** A pantry item the sentence can name. */
data class VoiceItem(val id: Long, val name: String, val unit: QtyUnit)

/**
 * Turns "ate 2 eggs", "bought rice for 3 euros" or "kebab outside 6.50" into something to log.
 * Works without the internet: plain word rules, no AI.
 */
object Voice {
    private val buyWords = setOf("bought", "buy", "buying", "got", "purchased", "purchase", "picked", "shopped", "restocked")
    private val useWords = setOf("ate", "eat", "eaten", "eating", "used", "use", "using", "had", "have", "drank", "drink", "finished", "cooked", "consumed", "took", "made")
    private val throwWords = listOf("threw away", "threw out", "thrown away", "thrown out", "throw away", "throw out", "binned", "in the bin", "expired", "spoiled", "spoilt", "rotten", "went bad", "gone bad", "went off", "mouldy", "moldy", "wasted")
    private val freeWords = listOf("for free", "free", "gift", "gifted", "given", "left me", "gave me", "got given")
    private val shareWords = setOf("shared", "share", "sharing", "gave", "friends", "friend")
    private val outWords = listOf(
        "outside", "restaurant", "cafe", "café", "canteen", "takeaway", "take away", "delivery", "wolt", "bolt food",
        "mcdonald", "mcdonalds", "kfc", "hesburger", "burger king", "kebab", "döner", "doner", "pizza", "subway", "street food", "eating out", "ate out",
    )
    private val snackWords = listOf("snack", "chips", "crisps", "chocolate", "candy", "sweets", "cookie", "cookies", "biscuit", "biscuits", "energy drink", "cola", "soda", "red bull")
    private val treatWords = listOf("treat", "dessert", "cake", "ice cream", "pastry", "donut", "doughnut")
    private val numberWords = mapOf(
        "a" to 1.0, "an" to 1.0, "one" to 1.0, "two" to 2.0, "three" to 3.0, "four" to 4.0, "five" to 5.0, "six" to 6.0,
        "seven" to 7.0, "eight" to 8.0, "nine" to 9.0, "ten" to 10.0, "eleven" to 11.0, "twelve" to 12.0, "half" to 0.5,
        "couple" to 2.0, "quarter" to 0.25, "dozen" to 12.0,
    )
    private val filler = setOf(
        "i", "i've", "ive", "just", "today", "now", "some", "the", "a", "an", "of", "for", "and", "for", "at", "my", "me", "with", "it", "was", "on",
        "log", "add", "please", "euro", "euros", "eur", "cents", "cent", "paid", "free", "threw", "away",
    ) + useWords + buyWords

    fun parse(text: String, items: List<VoiceItem>): Heard? {
        val original = text.trim()
        if (original.isEmpty()) return null
        var s = " " + normalise(original) + " "

        // Price first, then cut it out so its number isn't read as an amount.
        val (price, withoutPrice) = takePrice(s)
        s = withoutPrice
        val words = s.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val wordSet = words.toSet()
        val buying = words.any { it in buyWords }
        val using = words.any { it in useWords }
        val shared = words.any { it in shareWords }
        val tag = when {
            outWords.any { contains(s, it) } -> QuickTag.EATING_OUT
            snackWords.any { contains(s, it) } -> QuickTag.SNACK
            treatWords.any { contains(s, it) } -> QuickTag.TREAT
            else -> null
        }
        val clearlyOutside = listOf("outside", "restaurant", "cafe", "café", "canteen", "takeaway", "take away", "delivery", "wolt", "eating out", "ate out").any { contains(s, it) }

        val match = if (clearlyOutside) null else findItem(s, wordSet, items)
        // "threw away 2 eggs", "the milk expired": out of stock, not eaten.
        if (match != null && throwWords.any { contains(s, it) }) {
            val reason = when {
                listOf("expired").any { contains(s, it) } -> "Expired"
                listOf("spoiled", "spoilt", "rotten", "went bad", "gone bad", "went off", "mouldy", "moldy").any { contains(s, it) } -> "Went bad"
                else -> ""
            }
            return Heard.Throw(match.id, amountFor(s, match), reason)
        }
        // "got 5 noodles for free", "friends left me 2 rice": stock in, nothing spent.
        if (match != null && freeWords.any { contains(s, it) }) return Heard.Buy(match.id, amountFor(s, match), null, free = true)
        if (match != null && !(price != null && using && !buying)) {
            val amount = amountFor(s, match)
            if (buying) {
                val count = Regex("""\b(\d{1,3})\s+(?:packets?|packs?|bags?|bottles?)\b""").find(s)?.groupValues?.get(1)?.toIntOrNull()
                val measured = Regex("""\d\s*(?:kg|g|ml|l|grams?|litres?)\b""").containsMatchIn(s)
                if (count != null && count > 0 && measured && amount != null &&
                    match.unit in listOf(QtyUnit.KG,QtyUnit.GRAM,QtyUnit.ML,QtyUnit.LITRE)) {
                    val each = Regex("""(?:cents?|euros?|eur|[0-9])\s+(?:each|per pack(?:et)?)\b""").containsMatchIn(normalise(original))
                    return Heard.Buy(match.id, Qty.round(count * amount), if (each) price?.times(count.toLong()) else price)
                }
            }
            return if (buying || (price != null && !using)) Heard.Buy(match.id, amount, price) else Heard.Use(match.id, amount, shared)
        }
        return Heard.Quick(price, tag ?: QuickTag.OTHER, note(original))
    }

    /** Lowercase, "6,50" as "6.50", "€6" as "6 euro", punctuation out. */
    internal fun normalise(text: String): String =
        text.lowercase()
            .replace(Regex("(\\d),(\\d)"), "$1.$2")
            .replace(Regex("€\\s*(\\d+(?:\\.\\d+)?)"), "$1 euro")
            .replace("€", " euro ")
            .replace(Regex("(\\d)(euro|eur|kg|g|ml|l)\\b"), "$1 $2")
            .replace(Regex("[^a-z0-9.%'äöüčšžąęėįųū ]"), " ")
            .replace(Regex("(?<!\\d)\\.|\\.(?!\\d)"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun contains(s: String, phrase: String): Boolean = Regex("(?<![a-z])" + Regex.escape(phrase) + "(?![a-z])").containsMatchIn(s)

    private fun minor(value: String): Long? =
        runCatching { BigDecimal(value).setScale(2, RoundingMode.HALF_UP).movePointRight(2).longValueExact() }.getOrNull()?.takeIf { it in 0..100_000_00 }

    /** Finds a price: "6 euro 50", "6.50 euro", "50 cents", "for 3", "paid 4". Returns it in cents and the text without it. */
    internal fun takePrice(s: String): Pair<Long?, String> {
        val patterns = listOf(
            Regex(" (\\d+) (?:euro|euros|eur) (?:and )?(\\d{1,2})(?: cents?)? ") to { m: MatchResult -> minor(m.groupValues[1] + "." + m.groupValues[2].padStart(2, '0')) },
            Regex(" (\\d+(?:\\.\\d{1,2})?) (?:euro|euros|eur|eu) ") to { m: MatchResult -> minor(m.groupValues[1]) },
            Regex(" (\\d+) cents? ") to { m: MatchResult -> m.groupValues[1].toLongOrNull()?.takeIf { it < 100_000 } },
            Regex(" (?:for|cost|costs|paid|price|priced at) (\\d+(?:\\.\\d{1,2})?) ") to { m: MatchResult -> minor(m.groupValues[1]) },
        )
        for ((regex, read) in patterns) {
            val m = regex.find(s) ?: continue
            val value = read(m) ?: continue
            return value to s.removeRange(m.range).let { " $it " }
        }
        return null to s
    }

    private fun variants(name: String): List<String> {
        val n = normalise(name)
        if (n.isEmpty()) return emptyList()
        return listOf(n, n.removeSuffix("es"), n.removeSuffix("s"), n + "s", n + "es").filter { it.length >= 2 }.distinct()
    }

    /** The item whose full name is said (longest wins); otherwise one whose main word is said, if only one fits. */
    private fun findItem(s: String, words: Set<String>, items: List<VoiceItem>): VoiceItem? {
        val full = items.mapNotNull { item ->
            val hit = variants(item.name).filter { contains(s, it) }.maxByOrNull { it.length } ?: return@mapNotNull null
            item to hit.length
        }
        if (full.isNotEmpty()) return full.maxByOrNull { it.second }!!.first
        val partial = items.filter { item ->
            normalise(item.name).split(" ").filter { it.length >= 4 }.any { w -> variants(w).any { it in words } }
        }
        return partial.singleOrNull()
    }

    /** "2 eggs", "half a packet", "200 g of rice" for a kg item = 0.2, "50% of the milk" = 0.5. */
    internal fun amountFor(s: String, item: VoiceItem): Double? {
        val unitWord = Regex("(\\d+(?:\\.\\d+)?) ?(g|gram|grams|kg|kilo|kilos|kilogram|kilograms|ml|l|litre|litres|liter|liters|%|percent)(?![a-z])").find(s)
        if (unitWord != null) {
            val n = unitWord.groupValues[1].toDoubleOrNull() ?: return null
            val said = unitWord.groupValues[2]
            return convert(n, said, item.unit)
        }
        Regex("(?<![a-z.\\d])(\\d+(?:\\.\\d+)?)(?![a-z\\d])").find(s)?.let { m ->
            return m.groupValues[1].toDoubleOrNull()?.takeIf { it > 0 && it <= 10_000 }
        }
        val tokens = s.trim().split(" ")
        if ("half" in tokens) return 0.5
        if ("quarter" in tokens) return 0.25
        tokens.forEach { t -> numberWords[t]?.let { if (t != "a" && t != "an") return it } }
        return null
    }

    private fun convert(n: Double, said: String, unit: QtyUnit): Double? {
        val grams = said in setOf("g", "gram", "grams")
        val kilos = said in setOf("kg", "kilo", "kilos", "kilogram", "kilograms")
        val ml = said == "ml"
        val litres = said in setOf("l", "litre", "litres", "liter", "liters")
        val pct = said == "%" || said == "percent"
        val v = when {
            pct && unit == QtyUnit.LEVEL -> n / 100.0
            grams && unit == QtyUnit.KG -> n / 1000.0
            kilos && unit == QtyUnit.GRAM -> n * 1000.0
            ml && unit == QtyUnit.LITRE -> n / 1000.0
            litres && unit == QtyUnit.ML -> n * 1000.0
            else -> n
        }
        return Qty.round(v).takeIf { it > 0 }
    }

    /** A short title for a quick log: "Kebab after class" from "I ate a kebab after class for 6 euro". */
    internal fun note(original: String): String {
        val (_, rest) = takePrice(" " + normalise(original) + " ")
        val kept = rest.trim().split(" ").filter { it.isNotEmpty() && it !in filler && it.toDoubleOrNull() == null }
        val text = kept.joinToString(" ").take(60).trim()
        return text.replaceFirstChar { it.uppercase() }
    }
}
