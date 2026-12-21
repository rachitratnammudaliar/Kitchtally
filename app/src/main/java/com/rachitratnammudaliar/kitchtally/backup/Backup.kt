package com.rachitratnammudaliar.kitchtally.backup

import com.rachitratnammudaliar.kitchtally.data.Event
import com.rachitratnammudaliar.kitchtally.data.Barcode
import com.rachitratnammudaliar.kitchtally.data.Item
import com.rachitratnammudaliar.kitchtally.data.QuickLog
import com.rachitratnammudaliar.kitchtally.data.Recipe
import com.rachitratnammudaliar.kitchtally.data.ShoppingNote
import com.rachitratnammudaliar.kitchtally.domain.Categories
import com.rachitratnammudaliar.kitchtally.domain.Dish
import com.rachitratnammudaliar.kitchtally.domain.Pantry
import com.rachitratnammudaliar.kitchtally.domain.PlannedMeal
import com.rachitratnammudaliar.kitchtally.domain.WeekPlan
import com.rachitratnammudaliar.kitchtally.domain.Recipes
import com.rachitratnammudaliar.kitchtally.domain.EventType
import com.rachitratnammudaliar.kitchtally.domain.Life
import com.rachitratnammudaliar.kitchtally.domain.QtyUnit
import org.json.JSONArray
import org.json.JSONObject

/**
 * Plain JSON backups, readable by the Android and iOS apps. Photos stay on the phone.
 * Items are numbered within the file and events refer to those numbers.
 */
object Backup {
    private const val FORMAT = "kitchtally-backup"
    private const val VERSION = 6

    data class Contents(val items: List<Item>, val events: List<Event>, val notes: List<ShoppingNote> = emptyList(), val recipes: List<Recipe> = emptyList(), val dishes: List<Dish> = emptyList(), val meals: List<PlannedMeal> = emptyList(), val weekPlan: Map<Long, List<Long>> = emptyMap(), val quickLogs: List<QuickLog> = emptyList(), val barcodes: List<Barcode> = emptyList(), val kitValues: Map<String, Long> = emptyMap())

    fun encode(
        items: List<Item>, events: List<Event>, notes: List<ShoppingNote> = emptyList(), recipes: List<Recipe> = emptyList(),
        dishes: List<Dish> = emptyList(), meals: List<PlannedMeal> = emptyList(), weekPlan: Map<Long, List<Long>> = emptyMap(),
        quickLogs: List<QuickLog> = emptyList(),
        barcodes: List<Barcode> = emptyList(),
        kitValues: Map<String, Long> = emptyMap(),
    ): String {
        val itemsJson = JSONArray()
        items.forEach { i ->
            itemsJson.put(
                JSONObject()
                    .put("ref", i.id)
                    .put("name", i.name)
                    .put("category", i.category)
                    .put("unit", i.unit)
                    .put("life", i.life)
                    .put("lowAt", i.lowAt)
                    .put("refillNeeded", i.refillNeeded)
                    .put("notes", i.notes)
                    .put("createdAt", i.createdAt)
                    .put("step", i.step)
                    .put("hiddenFromList", i.hiddenFromList)
                    .put("noRebuy", i.noRebuy)
                    .put("buyPriority", i.buyPriority)
                    .put("skipUntil", i.skipUntil)
                    .put("longLasting", i.longLasting)
                    .put("lastsDays", i.lastsDays)
                    .put("expiryDay", i.expiryDay)
                    .put("packSize", i.packSize)
                    .put("unsure", i.unsure)
                    .put("countMeals", i.countMeals)
                    .put("mealsPerUnit", i.mealsPerUnit)
                    .put("lowInMeals", i.lowInMeals)
                    .put("groupName", i.groupName)
                    .put("homeOrder", i.homeOrder)
                    .put("hiddenHome", i.hiddenHome),
            )
        }
        val ids = items.map { it.id }.toSet()
        val eventsJson = JSONArray()
        events.filter { it.itemId in ids }.forEach { e ->
            eventsJson.put(
                JSONObject()
                    .put("item", e.itemId)
                    .put("type", e.type)
                    .put("epochDay", e.epochDay)
                    .put("quantity", e.quantity)
                    .put("priceMinor", e.priceMinor ?: JSONObject.NULL)
                    .put("shop", e.shop)
                    .put("note", e.note)
                    .put("createdAt", e.createdAt)
                    .put("countsFromDay", e.countsFromDay ?: JSONObject.NULL)
                    .put("craving", e.craving)
                    .put("onSale", e.onSale)
                    .put("free", e.free)
                    .put("valueMinor", e.valueMinor ?: JSONObject.NULL)
                    .put("expiryDay", e.expiryDay)
                    .put("brand", e.brand),
            )
        }
        val notesJson = JSONArray()
        notes.forEach { n -> notesJson.put(JSONObject().put("text", n.text).put("createdAt", n.createdAt)) }
        return JSONObject()
            .put("format", FORMAT)
            .put("version", VERSION)
            .put("items", itemsJson)
            .put("events", eventsJson)
            .put("shopping", notesJson)
            .put("recipes", JSONArray(recipes.map { r ->
                JSONObject().put("name", r.name).put("mealsAlone", r.mealsAlone).put("mealsShared", r.mealsShared)
                    .put("plannedDay", r.plannedDay).put("lines", JSONArray(r.lines))
            }))
            .put("dishes", JSONArray(dishes.map { d ->
                JSONObject().put("id", d.id).put("name", d.name).put("photo", d.photo).put("servings", d.meals)
                    .put("ingredients", JSONArray(d.ingredients)).put("optional", JSONArray(d.optional.toList()))
            }))
            .put("meals", JSONArray(meals.map { m -> JSONObject().put("dish", m.dishId).put("day", m.day).put("until", m.until) }))
            .put("weekPlan", WeekPlan.encode(weekPlan))
            .put("quickLogs", JSONArray(quickLogs.map { q ->
                JSONObject().put("epochDay", q.epochDay).put("amountMinor", q.amountMinor ?: JSONObject.NULL)
                    .put("tag", q.tag).put("note", q.note).put("createdAt", q.createdAt)
            }))
            .put("kitValues", JSONObject().also { o -> kitValues.forEach { (k, v) -> o.put(k, v) } })
            .put("barcodes", JSONArray(barcodes.map { JSONObject().put("code", it.code).put("itemId", it.itemId) }))
            .toString(2)
    }

    /**
     * Throws IllegalArgumentException if the file isn't a Kitchtally backup. Broken entries are skipped.
     * Returned items keep their file numbers as ids, and events point at those; the caller assigns real ids.
     */
    fun decode(text: String): Contents {
        val root = try {
            JSONObject(text)
        } catch (e: Exception) {
            throw IllegalArgumentException("This file isn't a Kitchtally backup.")
        }
        if (root.optString("format") != FORMAT) throw IllegalArgumentException("This file isn't a Kitchtally backup.")

        val items = mutableListOf<Item>()
        val itemsJson = root.optJSONArray("items") ?: JSONArray()
        for (i in 0 until itemsJson.length()) {
            val o = itemsJson.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            if (name.isEmpty() || !o.has("ref")) continue
            val lowAt = o.optDouble("lowAt", 1.0).let { if (it.isNaN() || it < 0) 1.0 else it.coerceAtMost(10_000.0) }
            val unit = QtyUnit.fromName(o.optString("unit"))
            val step = o.optDouble("step", Pantry.defaultStep(unit)).let { if (it.isNaN() || it <= 0) Pantry.defaultStep(unit) else it.coerceAtMost(10_000.0) }
            items += Item(
                id = o.optLong("ref"),
                name = name.take(60),
                category = o.optString("category", "Other").trim().ifBlank { "Other" }.let { Categories.renamed[it] ?: it }.take(40),
                unit = unit.name,
                life = Life.fromName(o.optString("life")).name,
                lowAt = lowAt,
                refillNeeded = o.optBoolean("refillNeeded", false),
                notes = o.optString("notes").take(4000),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                step = step,
                hiddenFromList = o.optBoolean("hiddenFromList", false),
                noRebuy = o.optBoolean("noRebuy", false),
                buyPriority = o.optInt("buyPriority", 1).coerceIn(0, 2),
                skipUntil = o.optLong("skipUntil", 0L).coerceAtLeast(0L),
                longLasting = o.optBoolean("longLasting", false),
                lastsDays = o.optInt("lastsDays", 0).coerceIn(0, 3650),
                expiryDay = o.optLong("expiryDay", 0L).coerceAtLeast(0L),
                unsure = o.optBoolean("unsure", false),
                packSize = o.optDouble("packSize", 0.0).let { if (it.isNaN() || it < 0) 0.0 else it.coerceAtMost(10_000.0) },
                countMeals = o.optBoolean("countMeals", false),
                mealsPerUnit = o.optDouble("mealsPerUnit", 0.0).let { if (it.isNaN() || it < 0) 0.0 else it.coerceAtMost(10_000.0) },
                lowInMeals = o.optBoolean("lowInMeals", false),
                groupName = o.optString("groupName").trim().take(30),
                homeOrder = o.optInt("homeOrder", 0),
                hiddenHome = o.optBoolean("hiddenHome", false),
            )
        }
        val refs = items.map { it.id }.toSet()
        val events = mutableListOf<Event>()
        val eventsJson = root.optJSONArray("events") ?: JSONArray()
        for (i in 0 until eventsJson.length()) {
            val o = eventsJson.optJSONObject(i) ?: continue
            val ref = o.optLong("item", -1)
            val quantity = o.optDouble("quantity", Double.NaN)
            if (ref !in refs || !o.has("epochDay") || quantity.isNaN() || quantity == 0.0) continue
            val type = EventType.fromName(o.optString("type"))
            if (type != EventType.ADJUST && quantity < 0) continue
            val price = if (o.isNull("priceMinor")) null else o.optLong("priceMinor", -1).takeIf { it >= 0 }
            events += Event(
                itemId = ref,
                type = type.name,
                epochDay = o.getLong("epochDay"),
                quantity = quantity,
                priceMinor = if (type == EventType.BOUGHT && !o.optBoolean("free", false)) price else null,
                shop = o.optString("shop").trim().take(40),
                note = o.optString("note").take(200),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                craving = type == EventType.BOUGHT && o.optBoolean("craving", false),
                onSale = type == EventType.BOUGHT && o.optBoolean("onSale", false),
                free = type == EventType.BOUGHT && o.optBoolean("free", false),
                brand = o.optString("brand").trim().take(30),
                valueMinor = if (type == EventType.BOUGHT && o.optBoolean("free", false) && o.has("valueMinor") && !o.isNull("valueMinor")) o.optLong("valueMinor").takeIf { it >= 0 } else null,
                expiryDay = if (type == EventType.BOUGHT) o.optLong("expiryDay", 0L).coerceAtLeast(0L) else 0L,
                countsFromDay = if (type == EventType.BOUGHT && o.has("countsFromDay") && !o.isNull("countsFromDay")) o.optLong("countsFromDay") else null,
            )
        }
        val notes = mutableListOf<ShoppingNote>()
        val notesJson = root.optJSONArray("shopping") ?: JSONArray()
        for (i in 0 until notesJson.length()) {
            val o = notesJson.optJSONObject(i) ?: continue
            val text = o.optString("text").trim()
            if (text.isNotEmpty()) notes += ShoppingNote(text = text.take(80), createdAt = o.optLong("createdAt", System.currentTimeMillis()))
        }
        val recipes = mutableListOf<Recipe>()
        val recipesJson = root.optJSONArray("recipes") ?: JSONArray()
        for (i in 0 until recipesJson.length()) {
            val o = recipesJson.optJSONObject(i) ?: continue
            val name = o.optString("name").trim()
            if (name.isEmpty()) continue
            recipes += Recipe(
                name = name.take(60),
                mealsAlone = o.optInt("mealsAlone", 4).coerceIn(1, 99),
                mealsShared = o.optInt("mealsShared", 2).coerceIn(1, 99),
                lines = (o.optJSONArray("lines") ?: JSONArray()).toString(),
                plannedDay = o.optLong("plannedDay", Recipes.NOT_PLANNED),
            )
        }
        val dishes = mutableListOf<Dish>()
        val dishesJson = root.optJSONArray("dishes") ?: JSONArray()
        for (i in 0 until dishesJson.length()) {
            val o = dishesJson.optJSONObject(i) ?: continue
            val name = o.optString("name").trim().take(80)
            if (name.isEmpty()) continue
            val ing = o.optJSONArray("ingredients") ?: JSONArray()
            val opt = o.optJSONArray("optional") ?: JSONArray()
            dishes += Dish(
                o.optLong("id", (i + 1).toLong()), name,
                (0 until ing.length()).map { ing.optLong(it) }.distinct(),
                (0 until opt.length()).map { opt.optLong(it) }.toSet(),
                "",
                o.optInt("servings", 1).coerceIn(1, 20),
            )
        }
        val meals = mutableListOf<PlannedMeal>()
        val mealsJson = root.optJSONArray("meals") ?: JSONArray()
        for (i in 0 until mealsJson.length()) {
            val o = mealsJson.optJSONObject(i) ?: continue
            meals += PlannedMeal(o.optLong("dish"), o.optLong("day"), o.optLong("until"))
        }
        val quickLogs = mutableListOf<QuickLog>()
        val quickJson = root.optJSONArray("quickLogs") ?: JSONArray()
        for (i in 0 until quickJson.length()) {
            val o = quickJson.optJSONObject(i) ?: continue
            if (!o.has("epochDay")) continue
            quickLogs += QuickLog(
                epochDay = o.optLong("epochDay"),
                amountMinor = if (o.isNull("amountMinor")) null else o.optLong("amountMinor", -1).takeIf { it >= 0 },
                tag = com.rachitratnammudaliar.kitchtally.domain.QuickTag.fromName(o.optString("tag")).name,
                note = o.optString("note").take(80),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
            )
        }
        val barcodes = mutableListOf<Barcode>()
        val codeJson = root.optJSONArray("barcodes") ?: JSONArray()
        for (i in 0 until codeJson.length()) {
            val o = codeJson.optJSONObject(i) ?: continue
            val read = com.rachitratnammudaliar.kitchtally.domain.Barcodes.read(o.optString("code"))
            if (read is com.rachitratnammudaliar.kitchtally.domain.Barcodes.Read.Product && o.has("itemId")) barcodes += Barcode(read.code, o.optLong("itemId"))
        }
        val kits = mutableMapOf<String, Long>()
        root.optJSONObject("kitValues")?.let { o -> o.keys().forEach { k -> o.optLong(k, -1).takeIf { it >= 0 }?.let { kits[k.take(30)] = it } } }
        return Contents(items, events, notes, recipes, dishes, meals, WeekPlan.decode(root.optString("weekPlan")), quickLogs, barcodes, kits)
    }
}
