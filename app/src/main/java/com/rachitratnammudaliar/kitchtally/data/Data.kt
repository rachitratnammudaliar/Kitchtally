package com.rachitratnammudaliar.kitchtally.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.rachitratnammudaliar.kitchtally.domain.Categories
import com.rachitratnammudaliar.kitchtally.domain.Counting
import com.rachitratnammudaliar.kitchtally.domain.Entry
import com.rachitratnammudaliar.kitchtally.domain.EventType
import com.rachitratnammudaliar.kitchtally.domain.Life
import com.rachitratnammudaliar.kitchtally.domain.QtyUnit
import com.rachitratnammudaliar.kitchtally.domain.RecipeLine
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

/** Something you keep at home: rice, bread, shampoo. */
@Entity(tableName = "items")
data class Item(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val category: String = "Other",
    val unit: String = QtyUnit.PACKET.name,
    val life: String = Life.MEDIUM.name,
    /** Running low at or below this amount. */
    val lowAt: Double = 1.0,
    /** Put on the shopping list by hand, even if there's still some left. */
    val refillNeeded: Boolean = false,
    /** File name of the item's photo in the app's private storage, or empty. */
    val photoFile: String = "",
    val notes: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    // Added in database version 2 (app 1.1.0).
    /** How much one tap of − or Shared takes, e.g. 0.5 kg of rice. */
    val step: Double = 1.0,
    /** Kept off the shopping list until it's bought again. */
    val hiddenFromList: Boolean = false,
    /** How many units one pack holds, e.g. 10 eggs; 0 if it isn't bought in packs. */
    val packSize: Double = 0.0,
    // Added in database version 3 (app 1.2.0).
    /** Not sure whether to buy it again: never put on the shopping list until switched off. */
    val unsure: Boolean = false,
    // Added in database version 4 (app 1.3.0).
    /** Show how many meals are left. Off for salt, oil and the like. */
    val countMeals: Boolean = false,
    /** Meals one unit makes (one full packet for % items). 0 until set. */
    val mealsPerUnit: Double = 0.0,
    /** [lowAt] is counted in meals. */
    val lowInMeals: Boolean = false,
    // Added in database version 6 (app 1.7.0).
    /** No need to buy again: never on the shopping list, shown in its own group. */
    val noRebuy: Boolean = false,
    // Added in database version 7 (app 1.8.0).
    /** Where it sits on To buy: 0 ASAP, 1 Priority (usual), 2 Anytime. Back to 1 once bought. */
    val buyPriority: Int = 1,
    // Added in database version 8 (app 1.9.0).
    /** Skipping it on To buy until this epoch day (not this week, or a break). 0 = not skipping. */
    val skipUntil: Long = 0,
    // Added in database version 9 (app 1.10.0).
    /** Lasts weeks or months (toothpaste, vitamins): kept out of the weekly bill, tracked on its own. */
    val longLasting: Boolean = false,
    /** About how many days one purchase lasts; 0 = not set. The app learns the real figure from your purchases. */
    val lastsDays: Int = 0,
    /** Best-before date (epoch day); 0 = none. */
    val expiryDay: Long = 0,
    // Added in database version 14 (app 1.30.0).
    /** A kit or group it belongs to ("Medicine kit"): shown as one tile on Pantry. Empty = none. */
    val groupName: String = "",
    /** Your own order on Pantry: below 0 at the front, above 0 at the end, 0 = the usual place. */
    val homeOrder: Int = 0,
    /** Kept off Pantry's Available and Out of stock (still in All items and Inventory). */
    val hiddenHome: Boolean = false,
)

/** Food that isn't a pantry item: a meal outside, a snack. Counts in the week, never becomes an item. */
@Entity(tableName = "quick_logs", indices = [Index("epochDay")])
data class QuickLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val epochDay: Long,
    /** What it cost, in cents. Null if not entered (someone else paid, say). */
    val amountMinor: Long? = null,
    val tag: String = "OTHER",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

/** Something to buy that isn't a pantry item, typed on the shopping list. */
@Entity(tableName = "shopping_notes")
data class ShoppingNote(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val text: String,
    val createdAt: Long = System.currentTimeMillis(),
)

/** One logged change to an item's stock. */
@Entity(
    tableName = "events",
    foreignKeys = [ForeignKey(entity = Item::class, parentColumns = ["id"], childColumns = ["itemId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("itemId"), Index("epochDay")],
)
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val itemId: Long,
    val type: String,
    val epochDay: Long,
    /** Always positive, except ADJUST which can be negative. */
    val quantity: Double,
    /** Total paid, in cents, for BOUGHT. Null if not entered. */
    val priceMinor: Long? = null,
    val shop: String = "",
    /** File name of a receipt photo, or empty. */
    val receiptFile: String = "",
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    /** For BOUGHT: the day this purchase starts counting on the Weekly tab (a shop for next week). Null = the day it happened. */
    val countsFromDay: Long? = null,
    // Added in database version 6 (app 1.7.0).
    /** Bought on a craving: an avoidable expense. */
    val craving: Boolean = false,
    // Added in database version 10 (app 1.11.0).
    /** For BOUGHT: the best-before date of this purchase (epoch day), 0 = none. */
    val expiryDay: Long = 0,
    // Added in database version 12 (app 1.27.0).
    /** For BOUGHT: bought on sale, so the price isn't taken as the usual one. */
    val onSale: Boolean = false,
    // Added in database version 13 (app 1.28.0).
    /** For BOUGHT: got for free (a gift, left by friends). Nothing spent; priceMinor stays null. */
    val free: Boolean = false,
    /** For a free BOUGHT: roughly what it's worth, used only for Inventory value. */
    val valueMinor: Long? = null,
    // Added in database version 14 (app 1.30.0).
    /** Brand or type (Yippee, Maggi). On a purchase: what was bought; on a use: what was used. Empty = not said. */
    val brand: String = "",
)

/** A product barcode linked to an item. One item can have several (a 3-pack and a 5-pack). */
@Entity(
    tableName = "barcodes",
    foreignKeys = [ForeignKey(entity = Item::class, parentColumns = ["id"], childColumns = ["itemId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("itemId")],
)
data class Barcode(
    @PrimaryKey val code: String,
    val itemId: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

fun Item.unitValue(): QtyUnit = QtyUnit.fromName(unit)

/** How this item is counted, for the stock rules. */
fun Item.counting(): Counting {
    val meals = if (countMeals) mealsPerUnit else 0.0
    return Counting(unitValue(), lowAt, meals, lowInMeals && meals > 0)
}

fun Item.lifeValue(): Life = Life.fromName(life)

fun QuickLog.toExtra(): com.rachitratnammudaliar.kitchtally.domain.Extra =
    com.rachitratnammudaliar.kitchtally.domain.Extra(LocalDate.ofEpochDay(epochDay), amountMinor, com.rachitratnammudaliar.kitchtally.domain.QuickTag.fromName(tag), note)

fun Event.typeValue(): EventType = EventType.fromName(type)

fun Event.date(): LocalDate = LocalDate.ofEpochDay(epochDay)

fun Event.toEntry(): Entry = Entry(typeValue(), date(), quantity, priceMinor, shop, countsFromDay?.let { LocalDate.ofEpochDay(it) }, craving, expiryDay.takeIf { it > 0 }?.let { LocalDate.ofEpochDay(it) }, id, createdAt, onSale, free, valueMinor,
    brand = brand,
    thrown = type == "USED" && note.startsWith(THREW_AWAY), reason = if (type == "USED" && note.startsWith(THREW_AWAY)) note.removePrefix(THREW_AWAY).removePrefix(" · ").trim() else "")

/** The note on a use that was thrown away, optionally followed by " · reason". */
const val THREW_AWAY = "Threw away"

@Dao
interface PantryDao {
    @Query("SELECT * FROM items ORDER BY name COLLATE NOCASE")
    fun observeItems(): Flow<List<Item>>

    @Query("SELECT * FROM events ORDER BY epochDay DESC, createdAt DESC")
    fun observeEvents(): Flow<List<Event>>

    @Query("SELECT * FROM shopping_notes ORDER BY createdAt")
    fun observeNotes(): Flow<List<ShoppingNote>>

    @Query("SELECT * FROM shopping_notes")
    suspend fun notes(): List<ShoppingNote>

    @Query("SELECT * FROM barcodes")
    fun observeBarcodes(): Flow<List<Barcode>>

    @Query("SELECT * FROM barcodes")
    suspend fun barcodes(): List<Barcode>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(barcode: Barcode)

    @Query("DELETE FROM barcodes WHERE itemId = :itemId")
    suspend fun deleteBarcodesFor(itemId: Long)

    @Query("SELECT * FROM quick_logs ORDER BY epochDay DESC, createdAt DESC")
    fun observeQuickLogs(): Flow<List<QuickLog>>

    @Query("SELECT * FROM quick_logs")
    suspend fun quickLogs(): List<QuickLog>

    @Insert
    suspend fun insert(log: QuickLog): Long

    @Update
    suspend fun update(log: QuickLog)

    @Query("DELETE FROM quick_logs WHERE id = :id")
    suspend fun deleteQuickLog(id: Long)

    @Insert
    suspend fun insert(note: ShoppingNote): Long

    @Query("DELETE FROM shopping_notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    /** Current stock, read straight from the database so quick taps never go below zero. */
    @Query("SELECT COALESCE(SUM(CASE WHEN type IN ('BOUGHT', 'ADJUST') THEN quantity ELSE -quantity END), 0) FROM events WHERE itemId = :id")
    suspend fun stockOf(id: Long): Double

    /** Marking an item as needed also means you're sure about buying it again. */
    @Query("UPDATE items SET refillNeeded = :needed, unsure = CASE WHEN :needed THEN 0 ELSE unsure END, noRebuy = CASE WHEN :needed THEN 0 ELSE noRebuy END WHERE id = :id")
    suspend fun setRefill(id: Long, needed: Boolean)

    @Query("UPDATE items SET unsure = :unsure, refillNeeded = CASE WHEN :unsure THEN 0 ELSE refillNeeded END, noRebuy = CASE WHEN :unsure THEN 0 ELSE noRebuy END WHERE id = :id")
    suspend fun setUnsure(id: Long, unsure: Boolean)

    @Query("UPDATE items SET noRebuy = :on, refillNeeded = CASE WHEN :on THEN 0 ELSE refillNeeded END, unsure = CASE WHEN :on THEN 0 ELSE unsure END WHERE id = :id")
    suspend fun setNoRebuy(id: Long, on: Boolean)

    @Query("SELECT * FROM recipes ORDER BY name COLLATE NOCASE")
    fun observeRecipes(): Flow<List<Recipe>>

    @Query("SELECT * FROM recipes")
    suspend fun recipes(): List<Recipe>

    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun recipe(id: Long): Recipe?

    @Insert
    suspend fun insert(recipe: Recipe): Long

    @Update
    suspend fun update(recipe: Recipe)

    @Delete
    suspend fun delete(recipe: Recipe)

    @Query("UPDATE recipes SET plannedDay = :day WHERE id = :id")
    suspend fun setPlanned(id: Long, day: Long)

    @Query("UPDATE items SET skipUntil = :until WHERE id = :id")
    suspend fun setSkipUntil(id: Long, until: Long)

    @Query("SELECT skipUntil FROM items WHERE id = :id")
    suspend fun skipUntilOf(id: Long): Long?

    @Query("UPDATE items SET buyPriority = :priority WHERE id = :id")
    suspend fun setBuyPriority(id: Long, priority: Int)

    @Query("SELECT * FROM items")
    suspend fun items(): List<Item>

    @Query("SELECT * FROM events")
    suspend fun events(): List<Event>

    @Query("SELECT * FROM items WHERE id = :id")
    suspend fun item(id: Long): Item?

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun event(id: Long): Event?

    @Query("SELECT COUNT(*) FROM items")
    suspend fun count(): Int

    @Insert
    suspend fun insert(item: Item): Long

    @Update
    suspend fun update(item: Item)

    @Delete
    suspend fun delete(item: Item)

    @Insert
    suspend fun insert(event: Event): Long

    @Update
    suspend fun update(event: Event)

    @Query("DELETE FROM events WHERE id = :id")
    suspend fun deleteEvent(id: Long)

    /** Moves purchases to count from [day] on the Weekly tab, or back to the day they happened (null). */
    @Query("UPDATE events SET countsFromDay = :day WHERE id IN (:ids)")
    suspend fun setCountsFrom(ids: List<Long>, day: Long?)

    /** After buying: off the manual list, and shown again if it was hidden. */
    @Query("UPDATE items SET refillNeeded = 0, hiddenFromList = 0, buyPriority = 1, skipUntil = 0 WHERE id = :id")
    suspend fun clearRefill(id: Long)

    @Transaction
    suspend fun insertItemWithEvents(item: Item, events: List<Event>): Long {
        val id = insert(item)
        events.forEach { insert(it.copy(itemId = id)) }
        return id
    }
}

/**
 * Version 1 -> 2 (app 1.0.0 -> 1.1.0): per-item "uses per tap" amount, "hide until bought",
 * pack size, and free-text shopping notes. Kilos and litres start at half a unit per tap.
 */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE items ADD COLUMN step REAL NOT NULL DEFAULT 1")
        db.execSQL("ALTER TABLE items ADD COLUMN hiddenFromList INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE items ADD COLUMN packSize REAL NOT NULL DEFAULT 0")
        db.execSQL("UPDATE items SET step = 0.5 WHERE unit IN ('KG', 'LITRE')")
        db.execSQL("CREATE TABLE IF NOT EXISTS shopping_notes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, text TEXT NOT NULL, createdAt INTEGER NOT NULL)")
    }
}

/** Version 2 -> 3 (app 1.1.0 -> 1.2.0): "not sure to buy again", and the new category names. */
val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE items ADD COLUMN unsure INTEGER NOT NULL DEFAULT 0")
        // Categories renamed in 1.2.0.
        Categories.renamed.forEach { (old, new) ->
            db.execSQL("UPDATE items SET category = ? WHERE category = ?", arrayOf<Any>(new, old))
        }
    }
}

/** Version 3 -> 4 (app 1.2 -> 1.3.0): counting meals, and "running low at" in meals. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE items ADD COLUMN countMeals INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE items ADD COLUMN mealsPerUnit REAL NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE items ADD COLUMN lowInMeals INTEGER NOT NULL DEFAULT 0")
    }
}

/** Version 4 -> 5 (app 1.3 -> 1.4.0): a purchase can count for next week. */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE events ADD COLUMN countsFromDay INTEGER")
    }
}

/** Version 5 -> 6 (app 1.6 -> 1.7.0): bought-on-a-craving purchases, and "no need to buy again" items. */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE events ADD COLUMN craving INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE items ADD COLUMN noRebuy INTEGER NOT NULL DEFAULT 0")
    }
}

/** A dish: ingredients picked from the pantry, how many meals one cook makes, and when it's planned. */
@Entity(tableName = "recipes")
data class Recipe(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    /** Meals from one cook when you eat it yourself. */
    val mealsAlone: Int = 4,
    /** Meals from one cook when you share it. */
    val mealsShared: Int = 2,
    /** The ingredients as JSON: [{"i":itemId,"n":needed,"a":amount}]. */
    val lines: String = "[]",
    /** -1 not planned, 0 some day this week, otherwise the epoch day it's planned for. */
    val plannedDay: Long = -1,
)

fun Recipe.lineList(): List<RecipeLine> = runCatching {
    val array = org.json.JSONArray(lines)
    (0 until array.length()).map { i ->
        val o = array.getJSONObject(i)
        RecipeLine(o.getLong("i"), o.optBoolean("n", true), o.optDouble("a", 0.0))
    }
}.getOrDefault(emptyList())

fun encodeLines(lines: List<RecipeLine>): String =
    org.json.JSONArray(lines.map { org.json.JSONObject().put("i", it.itemId).put("n", it.needed).put("a", it.amount) }).toString()

/** Version 6 -> 7 (app 1.7 -> 1.8.0): recipes, the meal plan, and ASAP / Priority / Anytime on To buy. */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS recipes (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, mealsAlone INTEGER NOT NULL, mealsShared INTEGER NOT NULL, lines TEXT NOT NULL, plannedDay INTEGER NOT NULL)")
        db.execSQL("ALTER TABLE items ADD COLUMN buyPriority INTEGER NOT NULL DEFAULT 1")
    }
}

/** Version 7 -> 8 (app 1.8 -> 1.9.0): skipping an item on To buy for a week, or a longer break. */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE items ADD COLUMN skipUntil INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE items ADD COLUMN longLasting INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE items ADD COLUMN lastsDays INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE items ADD COLUMN expiryDay INTEGER NOT NULL DEFAULT 0")
    }
}

val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE events ADD COLUMN expiryDay INTEGER NOT NULL DEFAULT 0")
    }
}

/** Version 10 -> 11 (app 1.26.0): quick logs for food that isn't a pantry item. */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS quick_logs (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, epochDay INTEGER NOT NULL, amountMinor INTEGER, tag TEXT NOT NULL, note TEXT NOT NULL, createdAt INTEGER NOT NULL)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_quick_logs_epochDay ON quick_logs (epochDay)")
    }
}

/** Version 11 -> 12 (app 1.27.0): barcodes, and purchases on sale. */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE events ADD COLUMN onSale INTEGER NOT NULL DEFAULT 0")
        db.execSQL("CREATE TABLE IF NOT EXISTS barcodes (code TEXT NOT NULL, itemId INTEGER NOT NULL, createdAt INTEGER NOT NULL, PRIMARY KEY(code), FOREIGN KEY(itemId) REFERENCES items(id) ON UPDATE NO ACTION ON DELETE CASCADE)")
        db.execSQL("CREATE INDEX IF NOT EXISTS index_barcodes_itemId ON barcodes (itemId)")
    }
}

/** Version 12 -> 13 (app 1.28.0): things got for free, with what they're worth. */
val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE events ADD COLUMN free INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE events ADD COLUMN valueMinor INTEGER")
    }
}

/** Version 13 -> 14 (app 1.30.0): kits, your own Pantry order, and brands. */
val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE items ADD COLUMN groupName TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE items ADD COLUMN homeOrder INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE items ADD COLUMN hiddenHome INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE events ADD COLUMN brand TEXT NOT NULL DEFAULT ''")
    }
}

@Database(entities = [Item::class, Event::class, ShoppingNote::class, Recipe::class, QuickLog::class, Barcode::class], version = 14, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {
    abstract fun pantry(): PantryDao

    companion object {
        const val DATABASE_NAME = "kitchtally.db"

        @Volatile
        private var instance: AppDatabase? = null

        fun get(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(context.applicationContext, AppDatabase::class.java, DATABASE_NAME)
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14)
                    .build().also { instance = it }
            }
    }
}
