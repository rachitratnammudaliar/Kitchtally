package com.rachitratnammudaliar.kitchtally.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.net.Uri
import android.os.Build
import android.util.LruCache
import androidx.core.content.FileProvider
import androidx.exifinterface.media.ExifInterface
import java.io.File
import java.util.UUID

/** Photos are copied, resized, into the app's private storage. Nothing leaves the phone. */
object PhotoStore {
    private const val MAX_SIZE = 1280

    private fun dir(context: Context): File = File(context.filesDir, "photos").apply { mkdirs() }

    fun file(context: Context, name: String): File? =
        if (name.isBlank()) null else File(dir(context), name).takeIf { it.exists() }

    /** A temporary file the camera app writes into. */
    fun cameraUri(context: Context): Uri {
        val folder = File(context.cacheDir, "camera").apply { mkdirs() }
        val file = File(folder, "capture.jpg")
        return FileProvider.getUriForFile(context, "${context.packageName}.files", file)
    }

    /** Copies and shrinks a picked or captured image. Returns the stored file name. */
    fun save(context: Context, uri: Uri): String {
        val bitmap = decode(context, uri) ?: throw IllegalArgumentException("Not an image this phone can read")
        val name = "${UUID.randomUUID()}.jpg"
        val out = File(dir(context), name)
        try {
            out.outputStream().use { if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it)) throw IllegalStateException("Couldn't save the image") }
        } catch (e: Exception) {
            out.delete()
            throw e
        }
        return name
    }

    /** Reads JPEG, PNG, WebP, HEIC, AVIF and GIF, upright and no bigger than [MAX_SIZE]. */
    private fun decode(context: Context, uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val viaDecoder = runCatching {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val scale = minOf(1f, MAX_SIZE.toFloat() / maxOf(w, h))
                    if (scale < 1f) decoder.setTargetSize(maxOf(1, (w * scale).toInt()), maxOf(1, (h * scale).toInt()))
                }
            }.getOrNull()
            // ImageDecoder already turns photos the right way up.
            if (viaDecoder != null) return viaDecoder
        }
        return decodeOld(context, uri)
    }

    internal fun decodeOld(context: Context, uri: Uri): Bitmap? {
        val resolver = context.contentResolver
        // Reading only the size always returns null, so the size comes from the options.
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        val stream = resolver.openInputStream(uri) ?: return null
        stream.use { BitmapFactory.decodeStream(it, null, bounds) }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= MAX_SIZE || bounds.outHeight / (sample * 2) >= MAX_SIZE) sample *= 2
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, BitmapFactory.Options().apply { inSampleSize = sample })
        } ?: return null

        val rotation = runCatching {
            resolver.openInputStream(uri)?.use {
                when (ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                    else -> 0f
                }
            } ?: 0f
        }.getOrDefault(0f)

        val scale = minOf(1f, MAX_SIZE.toFloat() / maxOf(decoded.width, decoded.height))
        if (scale == 1f && rotation == 0f) return decoded
        val matrix = Matrix().apply {
            postScale(scale, scale)
            postRotate(rotation)
        }
        return Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
    }

    fun delete(context: Context, name: String) {
        if (name.isNotBlank()) File(dir(context), name).delete()
    }

    fun load(context: Context, name: String): Bitmap? =
        file(context, name)?.let { runCatching { BitmapFactory.decodeFile(it.absolutePath) }.getOrNull() }

    /** Small cached copies for lists, so many photos don't use up memory. */
    private val thumbs = object : LruCache<String, Bitmap>(16 * 1024 * 1024) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    fun thumbnail(context: Context, name: String, sizePx: Int): Bitmap? {
        if (name.isBlank()) return null
        val key = "$name@$sizePx"
        thumbs.get(key)?.let { return it }
        val f = file(context, name) ?: return null
        return runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(f.absolutePath, bounds)
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= sizePx && bounds.outHeight / (sample * 2) >= sizePx) sample *= 2
            BitmapFactory.decodeFile(f.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
        }.getOrNull()?.also { thumbs.put(key, it) }
    }
}

/** Small on-device settings. */
class Prefs(context: Context) {
    private val prefs = context.getSharedPreferences("kitchtally", Context.MODE_PRIVATE)

    var preferredShop: String
        get() = prefs.getString("preferredShop","").orEmpty()
        set(value) = prefs.edit().putString("preferredShop",value.take(30)).apply()

    var currency: String
        get() = prefs.getString("currency", "EUR") ?: "EUR"
        set(value) = prefs.edit().putString("currency", value).apply()

    /** Money on the Weekly tab stays hidden until you ask for it. */
    var showSpending: Boolean
        get() = prefs.getBoolean("show_spending", false)
        set(value) = prefs.edit().putBoolean("show_spending", value).apply()

    /** First day of the week: 1 = Monday ... 7 = Sunday. */
    var weekStartDay: Int
        get() = prefs.getInt("week_start_day", 1).coerceIn(1, 7)
        set(value) = prefs.edit().putInt("week_start_day", value.coerceIn(1, 7)).apply()

    /** The day you pressed "Start new week" (epoch day); 0 = never. Weeks run seven days from it. */
    /** The day "Start new month" was pressed (epoch day), or 0. */
    var monthAnchorDay: Long
        get() = prefs.getLong("month_anchor_day", 0L)
        set(value) = prefs.edit().putLong("month_anchor_day", value).apply()

    /** The colours: dynamic, herb, berry, citrus or midnight. */
    var themeName: String
        get() = prefs.getString("theme_name", "herb") ?: "herb"
        set(value) = prefs.edit().putString("theme_name", value).apply()

    /** auto follows the phone; light or dark forces it. */
    var themeMode: String
        get() = prefs.getString("theme_mode", "auto") ?: "auto"
        set(value) = prefs.edit().putString("theme_mode", value).apply()

    /** The exact moment (millis) "Start new week" was tapped. Uses logged earlier that day are left out of the new week. */
    /** What each kit is worth as a whole ("Medicine kit" -> 2460 cents), when you'd rather not price every item. */
    var kitValues: Map<String, Long>
        get() = prefs.getString("kit_values", "").orEmpty().split('\n').mapNotNull { l ->
            val i = l.lastIndexOf('=')
            if (i <= 0) null else l.substring(0, i) to (l.substring(i + 1).toLongOrNull() ?: return@mapNotNull null)
        }.toMap()
        set(value) = prefs.edit().putString("kit_values", value.entries.joinToString("\n") { "${it.key.replace("\n", " ")}=${it.value}" }).apply()

    /** Set once 1.29.0 has started this week's spending from zero. */
    var spendResetDone: Boolean
        get() = prefs.getBoolean("spend_reset_129", false)
        set(value) = prefs.edit().putBoolean("spend_reset_129", value).apply()

    var weekStartedAtMs: Long
        get() = prefs.getLong("week_started_at_ms", 0L)
        set(value) = prefs.edit().putLong("week_started_at_ms", value).apply()

    var weekAnchorDay: Long
        get() = prefs.getLong("week_anchor_day", 0L)
        set(value) = prefs.edit().putLong("week_anchor_day", value).apply()

    /** The app version whose "What's new" you last saw; empty on a fresh install. */
    var lastSeenVersion: String
        get() = prefs.getString("last_seen_version", "") ?: ""
        set(value) = prefs.edit().putString("last_seen_version", value).apply()

    /** The first day the app was opened (epoch day), for the backup reminder. 0 = not yet. */
    var firstSeenDay: Long
        get() = prefs.getLong("first_seen_day", 0L)
        set(value) = prefs.edit().putLong("first_seen_day", value).apply()

    var lastBackupDay: Long
        get() = prefs.getLong("last_backup_day", 0L)
        set(value) = prefs.edit().putLong("last_backup_day", value).apply()

    var backupSnoozeUntil: Long
        get() = prefs.getLong("backup_snooze_until", 0L)
        set(value) = prefs.edit().putLong("backup_snooze_until", value).apply()

    /** The week (its first day, as an epoch day) whose To buy list you last went through with "Still want these?". */
    var weekReviewDay: Long
        get() = prefs.getLong("week_review_day", 0L)
        set(value) = prefs.edit().putLong("week_review_day", value).apply()

    /** "Shopping for next week" stays on until this day (the next week's first day), then switches itself off. 0 = off. */
    var forNextWeekUntil: Long
        get() = prefs.getLong("for_next_week_until", 0L)
        set(value) = prefs.edit().putLong("for_next_week_until", value).apply()

    /** Recipes, the meal planner and "Cook a meal". Off unless you turn them on. */
    var cookingOn: Boolean
        get() = prefs.getBoolean("cooking_on", false)
        set(value) = prefs.edit().putBoolean("cooking_on", value).apply()

    /** The Week agenda and the Meal rhythm. On unless you turn it off. */
    var weekPlanningOn: Boolean
        get() = prefs.getBoolean("week_planning_on", true)
        set(value) = prefs.edit().putBoolean("week_planning_on", value).apply()

    /** Weekly and monthly budgets shown on the home page and in the Week agenda. On unless you turn it off. */
    var budgetsOn: Boolean
        get() = prefs.getBoolean("budgets_on", true)
        set(value) = prefs.edit().putBoolean("budgets_on", value).apply()

    /** Show "meals per cooking" on dishes and in the agenda. */
    var showMealCount: Boolean
        get() = prefs.getBoolean("show_meal_count", true)
        set(value) = prefs.edit().putBoolean("show_meal_count", value).apply()

    /** One-time clean-out of earlier dishes and planned meals (version 1.16.0). */
    var mealsCleared116: Boolean
        get() = prefs.getBoolean("meals_cleared_116", false)
        set(value) = prefs.edit().putBoolean("meals_cleared_116", value).apply()

    /** Saved dishes (see Meals) and the ones planned for this week. */
    var dishesText: String
        get() = prefs.getString("dishes", "") ?: ""
        set(value) = prefs.edit().putString("dishes", value).apply()
    var plannedMealsText: String
        get() = prefs.getString("planned_meals", "") ?: ""
        set(value) = prefs.edit().putString("planned_meals", value).apply()

    /** The week agenda, e.g. "20600:3,5;20601:2". See WeekPlan. */
    var weekPlan: String
        get() = prefs.getString("week_plan", "") ?: ""
        set(value) = prefs.edit().putString("week_plan", value).apply()

    /** Shops you chose pictures for: "name|file" per line. See PlanList. */
    var shopLogos: String
        get() = prefs.getString("shop_logos", "") ?: ""
        set(value) = prefs.edit().putString("shop_logos", value).apply()

    /** Weekly numbers count from this day (epoch day) in the week that contains it. Default: Monday 7 December 2026. */
    var weekFreshFrom: Long
        get() = prefs.getLong("week_fresh_from", 20794L)
        set(value) = prefs.edit().putLong("week_fresh_from", value).apply()

    /** Items switched to Winter stock, with how many you plan to buy: "id:amount;id:amount". */
    var stockGoals: String
        get() = prefs.getString("stock_goals", "") ?: ""
        set(value) = prefs.edit().putString("stock_goals", value).apply()

    /** The plan list: things to buy with a quantity and an estimate. See PlanList. */
    var planList: String
        get() = prefs.getString("plan_list", "") ?: ""
        set(value) = prefs.edit().putString("plan_list", value).apply()

    /** The meal rhythm: 14 slots, each "dishId:percentLeft". See MealRhythm. */
    var mealRhythm: String
        get() = prefs.getString("meal_rhythm", "") ?: ""
        set(value) = prefs.edit().putString("meal_rhythm", value).apply()

    /** A notification before something expires. Off until you turn it on (it asks for permission). */
    var expiryReminders: Boolean
        get() = prefs.getBoolean("expiry_reminders", false)
        set(value) = prefs.edit().putBoolean("expiry_reminders", value).apply()

    /** How many days before the best-before date the reminder comes. */
    var expiryDaysBefore: Int
        get() = prefs.getInt("expiry_days_before", 2)
        set(value) = prefs.edit().putInt("expiry_days_before", value.coerceIn(0, 14)).apply()

    /** Items with a reminder currently scheduled, so old ones can be cancelled. */
    var scheduledExpiryIds: Set<String>
        get() = prefs.getStringSet("scheduled_expiry_ids", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("scheduled_expiry_ids", value).apply()

    /** Shops you hid from the shop buttons. */
    var hiddenShops: Set<String>
        get() = prefs.getStringSet("hidden_shops", emptySet()) ?: emptySet()
        set(value) = prefs.edit().putStringSet("hidden_shops", value).apply()

    /** Weekly budget in cents; 0 means off. */
    var weeklyBudgetMinor: Long
        get() = prefs.getLong("weekly_budget_minor", 0L)
        set(value) = prefs.edit().putLong("weekly_budget_minor", value.coerceAtLeast(0L)).apply()

    /** Monthly budget in cents; 0 means off. */
    var budgetMinor: Long
        get() = prefs.getLong("budget_minor", 0L)
        set(value) = prefs.edit().putLong("budget_minor", value.coerceAtLeast(0L)).apply()
}
