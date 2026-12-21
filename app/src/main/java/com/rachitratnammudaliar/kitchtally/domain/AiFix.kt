package com.rachitratnammudaliar.kitchtally.domain

/**
 * "Fix with AI": a short list of changes, one per line, that Claude or ChatGPT can write and you paste in.
 * The app stays offline: it only reads the pasted text, shows every change first, and applies the ones you keep.
 *
 *   SET Toothpaste = 1                 how much you have now
 *   USED Vitamin D3 Pills = 15         log a use
 *   RENAME Greeen Peas = Green Peas
 *   CATEGORY Creatine = Health
 *   NOTE Butter = Clever 82%
 *   KIT Saridon = Medicine kit         put in a kit (KIT Saridon = none takes it out)
 *   KIT VALUE Medicine kit = 65.00     one value for the whole kit
 *   ADD TO KIT Medicine kit = Saridon, 4 tablets, 03/2027
 *   HIDE Bubble gum / SHOW Bubble gum  on the Pantry home screen
 *   DELETE Medicine Kit
 */
object AiFix {
    sealed class Command {
        data class SetAmount(val item: String, val amount: Double) : Command()
        data class Used(val item: String, val amount: Double) : Command()
        data class Rename(val item: String, val newName: String) : Command()
        data class Category(val item: String, val category: String) : Command()
        data class Note(val item: String, val text: String) : Command()
        data class PutInKit(val item: String, val kit: String) : Command()
        data class KitValue(val kit: String, val minor: Long) : Command()
        data class AddToKit(val kit: String, val line: BulkLine) : Command()
        data class Hide(val item: String, val hidden: Boolean) : Command()
        data class Delete(val item: String) : Command()
    }

    /** One pasted line: what it will do, or why it can't. [item] is the name it found in your app. */
    data class Step(val source: String, val command: Command?, val item: String?, val label: String, val problem: String?) {
        val ok get() = problem == null && command != null
        val risky get() = command is Command.Delete
    }

    private val verbs = listOf("ADD TO KIT", "KIT VALUE", "SET", "USED", "RENAME", "CATEGORY", "NOTE", "KIT", "HIDE", "SHOW", "DELETE")

    /** Lines that aren't changes (a header, an explanation, code fences) are left out, not shown as errors. */
    fun parse(text: String): List<Pair<String, Command?>> = text.lines().mapNotNull { raw ->
        val line = raw.trim().trimStart('-', '•', '*', ' ', '>').trim().removeSuffix(";")
        if (line.isBlank() || line.startsWith("```") || line.startsWith("#")) return@mapNotNull null
        val verb = verbs.firstOrNull { line.uppercase().startsWith("$it ") } ?: return@mapNotNull null
        val rest = line.substring(verb.length).trim()
        val (left, right) = split(rest)
        val command: Command? = when (verb) {
            "SET" -> right?.let { number(it) }?.let { Command.SetAmount(clean(left), it) }
            "USED" -> right?.let { number(it) }?.let { if (it > 0) Command.Used(clean(left), it) else null }
            "RENAME" -> right?.let { clean(it) }?.takeIf { it.isNotEmpty() }?.let { Command.Rename(clean(left), it.take(60)) }
            "CATEGORY" -> right?.let { clean(it) }?.takeIf { it.isNotEmpty() }?.let { Command.Category(clean(left), it.take(30)) }
            "NOTE" -> right?.let { Command.Note(clean(left), clean(it).take(4000)) }
            "KIT" -> right?.let { k -> Command.PutInKit(clean(left), clean(k).let { if (it.equals("none", true)) "" else it.take(30) }) }
            "KIT VALUE" -> right?.let { Money.parseToMinor(it.replace("€", "").replace("eur", "", true).trim()) }?.let { Command.KitValue(clean(left).take(30), it) }
            "ADD TO KIT" -> right?.let { BulkAdd.parse(it).firstOrNull() }?.let { Command.AddToKit(clean(left).take(30), it) }
            "HIDE" -> Command.Hide(clean(rest), true)
            "SHOW" -> Command.Hide(clean(rest), false)
            "DELETE" -> Command.Delete(clean(rest))
            else -> null
        }
        line to command
    }

    /**
     * Checks each change against your items in order, so a RENAME or ADD earlier in the list counts for the lines after it.
     * A name matches exactly (any case), or as the only item that contains it.
     */
    fun plan(text: String, names: List<String>, kits: List<String>): List<Step> {
        val live = names.toMutableList()
        val liveKits = kits.toMutableList()
        fun find(name: String): Pair<String?, String?> {
            if (name.isEmpty()) return null to "No item name"
            live.firstOrNull { it.equals(name, true) }?.let { return it to null }
            val near = live.filter { it.contains(name, true) || name.contains(it, true) && it.length >= 3 }
            return when (near.size) {
                1 -> near[0] to null
                0 -> null to "No item called \"$name\""
                else -> null to "\"$name\" matches ${near.size} items: ${near.take(3).joinToString()}"
            }
        }
        return parse(text).map { (src, c) ->
            if (c == null) return@map Step(src, null, null, src, "Not understood")
            when (c) {
                is Command.SetAmount -> find(c.item).let { (found, p) -> val n = found ?: c.item; Step(src, c, found, "$n: set to ${fmt(c.amount)}", p ?: if (c.amount < 0) "Amount can't be below 0" else null) }
                is Command.Used -> find(c.item).let { (found, p) -> val n = found ?: c.item; Step(src, c, found, "$n: used ${fmt(c.amount)}", p) }
                is Command.Rename -> find(c.item).let { (found, p) -> val n = found ?: c.item;
                    val clash = live.any { it.equals(c.newName, true) && !it.equals(n, true) }
                    if (p == null && !clash) { live.remove(n); live.add(c.newName) }
                    Step(src, c, found, "Rename $n to ${c.newName}", p ?: if (clash) "There's already an item called ${c.newName}" else null)
                }
                is Command.Category -> find(c.item).let { (found, p) -> val n = found ?: c.item; Step(src, c, found, "$n: type ${c.category}", p) }
                is Command.Note -> find(c.item).let { (found, p) -> val n = found ?: c.item; Step(src, c, found, "$n: note \"${c.text.take(40)}\"", p) }
                is Command.PutInKit -> find(c.item).let { (found, p) -> val n = found ?: c.item;
                    if (p == null && c.kit.isNotEmpty() && liveKits.none { it.equals(c.kit, true) }) liveKits.add(c.kit)
                    Step(src, c, found, if (c.kit.isEmpty()) "Take $n out of its kit" else "Put $n in ${c.kit}", p)
                }
                is Command.KitValue -> Step(
                    src, c, null, "${c.kit} is worth ${Money.format(c.minor, "EUR")}",
                    if (liveKits.none { it.equals(c.kit, true) }) "No kit called ${c.kit} yet" else null,
                )
                is Command.AddToKit -> {
                    val clash = live.any { it.equals(c.line.name, true) }
                    if (!clash) { live.add(c.line.name); if (liveKits.none { it.equals(c.kit, true) }) liveKits.add(c.kit) }
                    Step(src, c, null, "Add ${c.line.name} (${fmt(c.line.amount)}) to ${c.kit}", if (clash) "There's already an item called ${c.line.name}: use KIT to move it" else null)
                }
                is Command.Hide -> find(c.item).let { (found, p) -> val n = found ?: c.item; Step(src, c, found, if (c.hidden) "Hide $n from Pantry" else "Show $n on Pantry", p) }
                is Command.Delete -> find(c.item).let { (found, p) -> val n = found ?: c.item;
                    if (p == null) live.remove(n)
                    Step(src, c, found, "Delete $n and its history", p)
                }
            }
        }
    }

    /** What to give Claude or ChatGPT: the rules, then what's in your app now. */
    fun prompt(lines: List<String>): String = buildString {
        appendLine("You are helping me fix my Kitchtally pantry app. Reply ONLY with change lines, one per line, in this exact format:")
        appendLine("SET <item> = <amount now>")
        appendLine("USED <item> = <amount>")
        appendLine("RENAME <item> = <new name>")
        appendLine("CATEGORY <item> = <type, e.g. Health, Personal care, Household, Staples>")
        appendLine("NOTE <item> = <text>")
        appendLine("KIT <item> = <kit name, or none>")
        appendLine("KIT VALUE <kit name> = <euros, e.g. 65.00>")
        appendLine("ADD TO KIT <kit name> = <name>, <amount and unit>, <MM/YYYY best-before, optional>")
        appendLine("HIDE <item>  /  SHOW <item>")
        appendLine("DELETE <item>")
        appendLine("Use item names exactly as listed. Amounts for 'level' items go from 0 (empty) to 1 (full).")
        appendLine()
        appendLine("My items now (name | type | unit | amount | kit):")
        lines.forEach { appendLine(it) }
        appendLine()
        appendLine("What I want changed:")
    }

    private fun split(s: String): Pair<String, String?> {
        val i = listOf(" = ", "=", " -> ", "->", ": ").map { s.indexOf(it) to it }.filter { it.first > 0 }.minByOrNull { it.first }
            ?: return s to null
        return s.substring(0, i.first) to s.substring(i.first + i.second.length).trim()
    }

    private fun clean(s: String) = s.trim().trim('"', '\'', '“', '”', '`').trim()
    private fun number(s: String) = s.trim().split(' ').first().replace(',', '.').toDoubleOrNull()
    private fun fmt(d: Double) = if (d == Math.floor(d)) d.toLong().toString() else "%.2f".format(java.util.Locale.ROOT, d).trimEnd('0')
}
