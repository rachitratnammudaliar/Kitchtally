@file:OptIn(kotlinx.coroutines.FlowPreview::class)

package com.rachitratnammudaliar.kitchtally.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.rachitratnammudaliar.kitchtally.backup.Backup
import com.rachitratnammudaliar.kitchtally.data.AppDatabase
import com.rachitratnammudaliar.kitchtally.data.Event
import com.rachitratnammudaliar.kitchtally.data.Item
import com.rachitratnammudaliar.kitchtally.data.PhotoStore
import com.rachitratnammudaliar.kitchtally.data.Recipe
import com.rachitratnammudaliar.kitchtally.data.encodeLines
import com.rachitratnammudaliar.kitchtally.data.lineList
import com.rachitratnammudaliar.kitchtally.domain.RecipeLine
import com.rachitratnammudaliar.kitchtally.domain.Recipes
import com.rachitratnammudaliar.kitchtally.data.Barcode
import com.rachitratnammudaliar.kitchtally.data.Prefs
import com.rachitratnammudaliar.kitchtally.data.QuickLog
import com.rachitratnammudaliar.kitchtally.data.toExtra
import com.rachitratnammudaliar.kitchtally.domain.Extra
import com.rachitratnammudaliar.kitchtally.domain.QuickTag
import com.rachitratnammudaliar.kitchtally.data.ShoppingNote
import com.rachitratnammudaliar.kitchtally.data.unitValue
import com.rachitratnammudaliar.kitchtally.data.toEntry
import com.rachitratnammudaliar.kitchtally.data.typeValue
import com.rachitratnammudaliar.kitchtally.domain.Entry
import com.rachitratnammudaliar.kitchtally.domain.Dish
import com.rachitratnammudaliar.kitchtally.domain.MealPlan
import com.rachitratnammudaliar.kitchtally.domain.Meals
import com.rachitratnammudaliar.kitchtally.domain.PlannedMeal
import com.rachitratnammudaliar.kitchtally.domain.MealRhythm
import com.rachitratnammudaliar.kitchtally.domain.PlanList
import com.rachitratnammudaliar.kitchtally.domain.PlannedBuy
import com.rachitratnammudaliar.kitchtally.domain.ShopLogo
import com.rachitratnammudaliar.kitchtally.domain.RhythmSlot
import com.rachitratnammudaliar.kitchtally.domain.WeekPlan
import com.rachitratnammudaliar.kitchtally.reminders.ExpiryReminders
import com.rachitratnammudaliar.kitchtally.widget.ShoppingWidget
import com.rachitratnammudaliar.kitchtally.domain.EventType
import com.rachitratnammudaliar.kitchtally.domain.Categories
import com.rachitratnammudaliar.kitchtally.domain.Life
import com.rachitratnammudaliar.kitchtally.domain.Pantry
import com.rachitratnammudaliar.kitchtally.domain.Qty
import com.rachitratnammudaliar.kitchtally.domain.Suggestions
import com.rachitratnammudaliar.kitchtally.domain.QtyUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.LocalDate

/** Everything the screens show, kept together so stock and lists always agree. */
data class PantryState(
    val items: List<Item>,
    val events: List<Event>,
    val notes: List<ShoppingNote> = emptyList(),
    val recipes: List<Recipe> = emptyList(),
    /** Items switched to Winter stock, with the amount to buy. */
    val stockGoals: Map<Long, Double> = emptyMap(),
    /** The weekly numbers start from this day in the week that contains it. */
    val weekFresh: java.time.LocalDate? = null,
    /** The moment "Start new week" was tapped, or 0: uses logged earlier that same day are left out of the new week. */
    val weekCutoffMs: Long = 0,
    /** Food that isn't a pantry item, newest first. */
    val quickLogs: List<QuickLog> = emptyList(),
    /** Product barcodes linked to items. */
    val barcodes: List<Barcode> = emptyList(),
) {
    private val itemByCode: Map<String, Long> by lazy { barcodes.associate { it.code to it.itemId } }
    fun itemForCode(code: String): Item? = itemByCode[code]?.let { item(it) }
    fun codesFor(itemId: Long): List<Barcode> = barcodes.filter { it.itemId == itemId }
    val extras: List<Extra> = quickLogs.map { it.toExtra() }
    private val cutoffDay: java.time.LocalDate? = weekCutoffMs.takeIf { it > 0 }?.let { java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate() }
    val eventsByItem: Map<Long, List<Event>> = events.groupBy { it.itemId }
    val entriesByItem: Map<Long, List<Entry>> = eventsByItem.mapValues { (_, l) ->
        l.map { e ->
            val entry = e.toEntry()
            // Uses and purchases logged before "Start new week" that day stay in stock but out of the new week.
            val use = entry.type == com.rachitratnammudaliar.kitchtally.domain.EventType.USED || entry.type == com.rachitratnammudaliar.kitchtally.domain.EventType.SHARED ||
                entry.type == com.rachitratnammudaliar.kitchtally.domain.EventType.BOUGHT
            if (use && cutoffDay != null && entry.date == cutoffDay && e.createdAt < weekCutoffMs) entry.copy(uncounted = true) else entry
        }
    }

    fun entries(id: Long): List<Entry> = entriesByItem[id].orEmpty()
    fun events(id: Long): List<Event> = eventsByItem[id].orEmpty()
    fun item(id: Long): Item? = items.firstOrNull { it.id == id }
    fun stock(id: Long): Double = Pantry.stock(entries(id))

    /** Face cream, toilet paper, shower gel and the like are counted in Budget, not in the weekly shop. */
    fun isLong(id: Long): Boolean = isStock(id) || item(id)?.let { it.longLasting || Categories.isLongLasting(it.category) } == true

    /** Winter stock: switched on for the item, or in the Stock category. */
    fun isStock(id: Long): Boolean = id in stockGoals || item(id)?.let { Categories.isStock(it.category) } == true

    /** Shop names typed before, newest first, for the shop buttons. */
    val usedShops: List<String> = events.sortedByDescending { it.createdAt }.map { it.shop }.filter { it.isNotBlank() }
    val usedCategories: List<String> = items.map { it.category }
}

class PantryViewModel(app: Application) : AndroidViewModel(app) {
    private val db = AppDatabase.get(app)
    private val dao = db.pantry()
    private val prefs = Prefs(app)
    var preferredShop: String
        get() = prefs.preferredShop
        set(value) { prefs.preferredShop = value }

    private val _cookingOn = MutableStateFlow(prefs.cookingOn)
    /** Recipes, meal planner and "Cook a meal"; off unless switched on in Settings. */
    val cookingOn: StateFlow<Boolean> = _cookingOn.asStateFlow()

    fun setCookingOn(on: Boolean) {
        prefs.cookingOn = on
        _cookingOn.value = on
    }

    private val _weekPlanningOn = MutableStateFlow(prefs.weekPlanningOn)
    /** The Week agenda and Meal rhythm; switch off in Settings → Features. */
    val weekPlanningOn: StateFlow<Boolean> = _weekPlanningOn.asStateFlow()

    fun setWeekPlanningOn(on: Boolean) {
        prefs.weekPlanningOn = on
        _weekPlanningOn.value = on
    }

    private val _budgetsOn = MutableStateFlow(prefs.budgetsOn)
    /** Budgets shown or hidden; the amounts you set are kept either way. */
    val budgetsOn: StateFlow<Boolean> = _budgetsOn.asStateFlow()

    fun setBudgetsOn(on: Boolean) {
        prefs.budgetsOn = on
        _budgetsOn.value = on
    }

    private val _buyPlan = MutableStateFlow(PlanList.decode(prefs.planList))
    /** What you plan to buy, with estimates; separate from the shopping list. */
    val buyPlan: StateFlow<List<PlannedBuy>> = _buyPlan.asStateFlow()

    private fun saveBuyPlan(next: List<PlannedBuy>) {
        prefs.planList = PlanList.encode(next)
        _buyPlan.value = next
    }

    private val _shops = MutableStateFlow(PlanList.decodeShops(prefs.shopLogos))
    /** Shops with their pictures, for "where to buy". */
    val shops: StateFlow<List<ShopLogo>> = _shops.asStateFlow()

    fun shopSave(shop: ShopLogo) {
        val next = _shops.value.filter { !it.name.equals(shop.name, ignoreCase = true) } + shop
        prefs.shopLogos = PlanList.encodeShops(next)
        _shops.value = next
    }

    fun shopRemove(name: String) {
        val next = _shops.value.filter { it.name != name }
        prefs.shopLogos = PlanList.encodeShops(next)
        _shops.value = next
    }

    fun buyAdd(buy: PlannedBuy) = saveBuyPlan(_buyPlan.value + buy)
    fun buyRemove(index: Int) = saveBuyPlan(_buyPlan.value.filterIndexed { i, _ -> i != index })
    fun buyClear() = saveBuyPlan(emptyList())

    private val _rhythm = MutableStateFlow(MealRhythm.decode(prefs.mealRhythm))
    /** The 14 meal slots and how much of each cooked dish is left. */
    val rhythm: StateFlow<List<RhythmSlot>> = _rhythm.asStateFlow()

    private fun saveRhythm(next: List<RhythmSlot>) {
        prefs.mealRhythm = MealRhythm.encode(next)
        _rhythm.value = next
    }

    fun rhythmSetDish(slot: Int, dishId: Long) = saveRhythm(MealRhythm.setDish(_rhythm.value, slot, dishId))

    fun rhythmSetLeft(slot: Int, percent: Int) = saveRhythm(MealRhythm.setLeft(_rhythm.value, slot, percent, _dishes.value.map { it.id }.toSet()))

    fun rhythmRestart() = saveRhythm(MealRhythm.restart(_rhythm.value))

    fun rhythmClear() = saveRhythm(MealRhythm.empty())

    private val _weekPlan = MutableStateFlow(WeekPlan.decode(prefs.weekPlan))
    /** The week agenda: epoch day to the items planned for it. */
    val weekPlan: StateFlow<Map<Long, List<Long>>> = _weekPlan.asStateFlow()

    fun planToggle(day: Long, itemId: Long) {
        val next = WeekPlan.toggle(_weekPlan.value, day, itemId)
        prefs.weekPlan = WeekPlan.encode(next)
        _weekPlan.value = next
    }

    // 1.16.0 starts the meal planner fresh: earlier dishes and planned meals are cleared once.
    private val mealsCleared: Boolean = run {
        if (!prefs.mealsCleared116) {
            MealPlan.decodeDishes(prefs.dishesText).forEach { d -> if (d.photo.isNotBlank()) viewModelScope.launch(Dispatchers.IO) { PhotoStore.delete(getApplication(), d.photo) } }
            prefs.dishesText = ""
            prefs.plannedMealsText = ""
            prefs.mealsCleared116 = true
        }
        true
    }

    private val _showMealCount = MutableStateFlow(prefs.showMealCount)
    val showMealCount: StateFlow<Boolean> = _showMealCount.asStateFlow()
    fun setShowMealCount(on: Boolean) {
        prefs.showMealCount = on
        _showMealCount.value = on
    }

    private val _dishes = MutableStateFlow(MealPlan.decodeDishes(prefs.dishesText))
    val dishes: StateFlow<List<Dish>> = _dishes.asStateFlow()
    private val _plannedMeals = MutableStateFlow(MealPlan.decodePlan(prefs.plannedMealsText))
    val plannedMeals: StateFlow<List<PlannedMeal>> = _plannedMeals.asStateFlow()

    /** Creates a dish (id 0) or updates one. Returns its id. */
    fun saveDish(id: Long, name: String, ingredients: List<Long>, optional: Set<Long> = emptySet(), photo: String = "", meals: Int = 1): Long {
        val real = if (id == 0L) MealPlan.nextId(_dishes.value) else id
        val dish = Dish(real, name.trim(), ingredients.distinct(), optional.intersect(ingredients.toSet()), photo, meals.coerceIn(1, 20))
        val next = if (_dishes.value.any { it.id == real }) _dishes.value.map { if (it.id == real) dish else it } else _dishes.value + dish
        prefs.dishesText = MealPlan.encodeDishes(next)
        _dishes.value = next
        return real
    }

    /** Whatever the planned meals need and you're out of or low on goes on the shopping list by itself. */
    fun syncMealShopping(today: LocalDate) {
        val st = state.value ?: return
        val planned = MealPlan.upcoming(_plannedMeals.value, today.toEpochDay()).mapNotNull { m -> _dishes.value.firstOrNull { it.id == m.dishId } }
        MealPlan.shopping(planned) { ingredientOk(st, it, today) }.forEach { id ->
            val item = st.item(id) ?: return@forEach
            if (!onShoppingList(item, st, today)) setRefillNeeded(item, true)
        }
    }

    fun deleteDish(id: Long) {
        _dishes.value.firstOrNull { it.id == id }?.photo?.takeIf { it.isNotBlank() }?.let { discardPhoto(it) }
        val next = _dishes.value.filter { it.id != id }
        prefs.dishesText = MealPlan.encodeDishes(next)
        _dishes.value = next
        val plan = _plannedMeals.value.filter { it.dishId != id }
        prefs.plannedMealsText = MealPlan.encodePlan(plan)
        _plannedMeals.value = plan
    }

    fun planMeal(dishId: Long, day: Long, today: LocalDate) {
        val until = if (day > 0) day else today.toEpochDay() + 6
        val plan = _plannedMeals.value + PlannedMeal(dishId, day, until)
        prefs.plannedMealsText = MealPlan.encodePlan(plan)
        _plannedMeals.value = plan
    }

    fun unplanMeal(meal: PlannedMeal) {
        val plan = _plannedMeals.value - meal
        prefs.plannedMealsText = MealPlan.encodePlan(plan)
        _plannedMeals.value = plan
    }

    fun planClear() {
        prefs.plannedMealsText = ""
        _plannedMeals.value = emptyList()
        prefs.weekPlan = ""
        _weekPlan.value = emptyMap()
    }

    private val _hiddenShops = MutableStateFlow(prefs.hiddenShops)
    val hiddenShops: StateFlow<Set<String>> = _hiddenShops.asStateFlow()

    fun setShopHidden(shop: String, hidden: Boolean) {
        val next = if (hidden) _hiddenShops.value + shop else _hiddenShops.value - shop
        prefs.hiddenShops = next
        _hiddenShops.value = next
    }

    private val _expiryOn = MutableStateFlow(prefs.expiryReminders)
    /** A phone notification before something expires. */
    val expiryOn: StateFlow<Boolean> = _expiryOn.asStateFlow()
    private val _expiryDays = MutableStateFlow(prefs.expiryDaysBefore)
    val expiryDays: StateFlow<Int> = _expiryDays.asStateFlow()

    fun setExpiryOn(on: Boolean) {
        prefs.expiryReminders = on
        _expiryOn.value = on
        reschedule()
    }

    fun setExpiryDays(days: Int) {
        prefs.expiryDaysBefore = days
        _expiryDays.value = prefs.expiryDaysBefore
        reschedule()
    }

    private fun reschedule() {
        state.value?.let { runCatching { ExpiryReminders.schedule(getApplication(), it, prefs) } }
    }

    /** Logs everything left of an item as thrown away (a use, with a note), and returns its id so it can be undone. */
    fun throwAway(itemId: Long, quantity: Double, reason: String = "", onLogged: (Long) -> Unit = {}) {
        if (quantity <= 0) return
        viewModelScope.launch {
            val id = tapLock.withLock {
                val q = Qty.round(minOf(quantity, dao.stockOf(itemId)))
                if (q <= 0) return@launch
                val note = if (reason.isBlank()) com.rachitratnammudaliar.kitchtally.data.THREW_AWAY else "${com.rachitratnammudaliar.kitchtally.data.THREW_AWAY} · ${reason.trim().take(30)}"
                dao.insert(Event(itemId = itemId, type = EventType.USED.name, epochDay = LocalDate.now().toEpochDay(), quantity = q, note = note))
            }
            onLogged(id)
        }
    }

    private fun decodeGoals(text: String): Map<Long, Double> = text.split(';').mapNotNull { p ->
        val a = p.split(':')
        val id = a.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
        id to (a.getOrNull(1)?.toDoubleOrNull() ?: 0.0)
    }.toMap()

    private val _stockGoals = MutableStateFlow(decodeGoals(prefs.stockGoals))

    /** Switches Winter stock on or off for an item. On: [goal] is how many to buy, and the item goes on the shopping list. */
    fun setStock(item: Item, on: Boolean, goal: Double = 0.0) {
        val next = if (on) _stockGoals.value + (item.id to goal.coerceAtLeast(0.0)) else _stockGoals.value - item.id
        prefs.stockGoals = next.entries.joinToString(";") { "${it.key}:${it.value}" }
        _stockGoals.value = next
        viewModelScope.launch { dao.update((dao.item(item.id) ?: return@launch).copy(refillNeeded = on, hiddenFromList = if (on) false else dao.item(item.id)?.hiddenFromList ?: false)) }
    }

    /** The moment the current week was started, but only while that week is still the one begun that day (an Undo drops it). */
    private fun effectiveCutoff(): Long {
        val ms = prefs.weekStartedAtMs
        if (ms <= 0L || prefs.weekAnchorDay <= 0L) return 0L
        val day = java.time.Instant.ofEpochMilli(ms).atZone(java.time.ZoneId.systemDefault()).toLocalDate().toEpochDay()
        return if (day == prefs.weekAnchorDay) ms else 0L
    }
    private val _cutoffMs = MutableStateFlow(effectiveCutoff())

    val state: StateFlow<PantryState?> = combine(dao.observeItems(), dao.observeEvents(), combine(dao.observeNotes(), dao.observeQuickLogs(), dao.observeBarcodes()) { n, q, b -> Triple(n, q, b) }, dao.observeRecipes(), combine(_cookingOn, _stockGoals, _cutoffMs) { c, s, m -> Triple(c, s, m) }) { items, events, notesAndLogs, recipes, flags ->
        // With cooking off, recipes are hidden everywhere (the data stays safe).
        val (cooking, goals, cutoff) = flags
        val (notes, logs, codes) = notesAndLogs
        PantryState(items, events, notes, if (cooking) recipes else emptyList(), goals, java.time.LocalDate.ofEpochDay(prefs.weekFreshFrom), cutoff, logs, codes)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    init {
        viewModelScope.launch {
            state.collect { s -> if (s != null && s.items.isNotEmpty()) runCatching { dailyCopy() } }
        }
        // Keep the reminders matching the data: whenever anything changes, set them again.
        viewModelScope.launch {
            state.collect { s -> if (s != null) runCatching { ExpiryReminders.schedule(getApplication(), s, prefs) } }
        }
    }

    /** Quick taps are handled one at a time, so stock can't go below zero. */
    private val tapLock = Mutex()

    private val _currency = MutableStateFlow(prefs.currency)
    val currency: StateFlow<String> = _currency.asStateFlow()

    fun setCurrency(code: String) {
        prefs.currency = code
        _currency.value = code
    }

    private val _showSpending = MutableStateFlow(prefs.showSpending)
    val showSpending: StateFlow<Boolean> = _showSpending.asStateFlow()

    fun setShowSpending(show: Boolean) {
        prefs.showSpending = show
        _showSpending.value = show
    }

    private val _weekStartDay = MutableStateFlow(prefs.weekStartDay)
    val weekStartDay: StateFlow<Int> = _weekStartDay.asStateFlow()

    fun setWeekStartDay(day: Int) {
        prefs.weekStartDay = day
        _weekStartDay.value = prefs.weekStartDay
        // Choosing a first day starts the weeks over from that day.
        setWeekAnchor(0L)
        // The old switch was worked out for the old week.
        setForNextWeek(false)
    }

    private val _forNextWeekUntil = MutableStateFlow(prefs.forNextWeekUntil)
    /** Epoch day the "shopping for next week" switch lasts until; it is on while today is before it. */
    val forNextWeekUntil: StateFlow<Long> = _forNextWeekUntil.asStateFlow()

    fun setForNextWeek(on: Boolean) {
        val until = if (on) Pantry.weekStart(LocalDate.now(), DayOfWeek.of(prefs.weekStartDay)).plusWeeks(1).toEpochDay() else 0L
        prefs.forNextWeekUntil = until
        _forNextWeekUntil.value = until
    }

    /** True once after an update, so the app can say what changed. A fresh install shows nothing. */
    fun shouldShowWhatsNew(): Boolean {
        val current = com.rachitratnammudaliar.kitchtally.BuildConfig.VERSION_NAME
        val seen = prefs.lastSeenVersion
        if (seen.isEmpty()) { prefs.lastSeenVersion = current; return false }
        return seen != current
    }

    fun markWhatsNewSeen() {
        prefs.lastSeenVersion = com.rachitratnammudaliar.kitchtally.BuildConfig.VERSION_NAME
    }

    private val _backupTick = MutableStateFlow(0)
    val backupTick: StateFlow<Int> = _backupTick.asStateFlow()

    /** A month since the last backup (or since first use), and you have some data worth keeping. */
    fun backupDue(today: LocalDate, itemCount: Int): Boolean {
        val now = today.toEpochDay()
        if (prefs.firstSeenDay == 0L) prefs.firstSeenDay = now
        if (itemCount < 5 || now < prefs.backupSnoozeUntil) return false
        return now - maxOf(prefs.lastBackupDay, prefs.firstSeenDay) >= 30
    }

    fun snoozeBackup(today: LocalDate) {
        prefs.backupSnoozeUntil = today.toEpochDay() + 14
        _backupTick.value++
    }

    private val _weekReviewDay = MutableStateFlow(prefs.weekReviewDay)
    val weekReviewDay: StateFlow<Long> = _weekReviewDay.asStateFlow()

    fun markWeekReviewed(weekStart: Long) {
        prefs.weekReviewDay = weekStart
        _weekReviewDay.value = weekStart
    }

    /**
     * Skip these on To buy until [until] (an epoch day; 0 brings them back). [onDone] gets an Undo
     * that puts every item's skip back the way it was.
     */
    fun skipItems(items: List<Item>, until: Long, onDone: (undo: () -> Unit) -> Unit = {}) {
        viewModelScope.launch {
            val before = items.associate { it.id to it.skipUntil }
            items.forEach { dao.setSkipUntil(it.id, until) }
            onDone { viewModelScope.launch { before.forEach { (id, old) -> dao.setSkipUntil(id, old) } } }
        }
    }

    private val _weekAnchorDay = MutableStateFlow(prefs.weekAnchorDay)
    /** The day "Start new week" was pressed (epoch day), or 0. */
    val weekAnchorDay: StateFlow<Long> = _weekAnchorDay.asStateFlow()

    /** Today becomes day one of a new week. Returns the old anchor, for Undo. */
    fun startNewWeek(today: LocalDate): Long {
        val before = prefs.weekAnchorDay
        prefs.weekStartedAtMs = System.currentTimeMillis()
        setWeekAnchor(today.toEpochDay())
        return before
    }

    private val _monthAnchorDay = MutableStateFlow(prefs.monthAnchorDay)
    /** The day "Start new month" was pressed (epoch day), or 0. */
    val monthAnchorDay: StateFlow<Long> = _monthAnchorDay.asStateFlow()

    /** Today becomes day one of a new month and of a new week. Returns the old week and month days, for Undo. */
    fun startNewMonth(today: LocalDate): Pair<Long, Long> {
        val before = prefs.weekAnchorDay to prefs.monthAnchorDay
        prefs.weekStartedAtMs = System.currentTimeMillis()
        setWeekAnchor(today.toEpochDay())
        setMonthAnchor(today.toEpochDay())
        return before
    }

    fun setMonthAnchor(day: Long) {
        prefs.monthAnchorDay = day
        _monthAnchorDay.value = day
    }

    fun setWeekAnchor(day: Long) {
        prefs.weekAnchorDay = day
        _weekAnchorDay.value = day
        _cutoffMs.value = effectiveCutoff()
    }

    /** Where a purchase made right now should start counting, or null for this week. */
    private fun buyCountsFrom(): Long? = prefs.forNextWeekUntil.takeIf { it > LocalDate.now().toEpochDay() }

    private val _weeklyBudgetMinor = MutableStateFlow(prefs.weeklyBudgetMinor)
    /** What you want to spend on the weekly shop (long-lasting things not counted). 0 = off. */
    val weeklyBudgetMinor: StateFlow<Long> = _weeklyBudgetMinor.asStateFlow()

    fun setWeeklyBudget(minor: Long) {
        prefs.weeklyBudgetMinor = minor
        _weeklyBudgetMinor.value = prefs.weeklyBudgetMinor
    }

    private val _budgetMinor = MutableStateFlow(prefs.budgetMinor)
    val budgetMinor: StateFlow<Long> = _budgetMinor.asStateFlow()

    fun setBudget(minor: Long) {
        prefs.budgetMinor = minor
        _budgetMinor.value = prefs.budgetMinor
    }

    init {
        // 1.29.0: spending this week starts again from zero, once.
        if (!prefs.spendResetDone) {
            prefs.spendResetDone = true
            startNewWeek(LocalDate.now())
        }
    }

    init {
        // Keep the home screen widget in step with every change.
        viewModelScope.launch {
            combine(dao.observeItems(), dao.observeEvents(), dao.observeNotes()) { _, _, _ -> Unit }
                .debounce(500)
                .collect { ShoppingWidget.refresh(getApplication()) }
        }
    }

    /**
     * Cook: one meal from each chosen item (or one tap's worth if it doesn't count meals), logged
     * together and undone together. Never takes more than is left.
     */
    fun cook(items: List<Item>, shared: Boolean, onDone: (message: String, undo: () -> Unit) -> Unit) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val ids = tapLock.withLock {
                db.withTransaction {
                    items.mapNotNull { item ->
                        val amount = Pantry.useAmount(Meals.cookAmount(item.step, if (item.countMeals) item.mealsPerUnit else 0.0), dao.stockOf(item.id))
                        if (amount <= 0) return@mapNotNull null
                        val type = if (shared) EventType.SHARED else EventType.USED
                        dao.insert(Event(itemId = item.id, type = type.name, epochDay = LocalDate.now().toEpochDay(), quantity = amount, note = "Cooked"))
                    }
                }
            }
            if (ids.isEmpty()) return@launch
            val names = items.joinToString(", ") { it.name }
            onDone("Cooked with $names") { viewModelScope.launch { db.withTransaction { ids.forEach { dao.deleteEvent(it) } } } }
        }
    }

    /** "Done shopping": everything ticked is bought at once, at last time's amount, shop and price. */
    fun doneShopping(state: PantryState, items: List<Item>, onDone: (message: String, undo: () -> Unit) -> Unit) {
        if (items.isEmpty()) return
        val today = LocalDate.now().toEpochDay()
        viewModelScope.launch {
            val buys = tapLock.withLock {
                db.withTransaction {
                    items.map { item ->
                        val entries = state.entries(item.id)
                        val amount = Pantry.buyAmount(item.unitValue(), entries, item.packSize)
                        val shop = Pantry.lastPriced(entries)?.shop?.takeIf { it.isNotBlank() } ?: Pantry.lastBought(entries)?.shop ?: ""
                        val id = dao.insert(
                            Event(itemId = item.id, type = EventType.BOUGHT.name, epochDay = today, quantity = amount, priceMinor = Pantry.expectedPriceMinor(item.unitValue(), entries, item.packSize), shop = shop, countsFromDay = buyCountsFrom()),
                        )
                        dao.clearRefill(item.id)
                        QuickBuy(id, amount, item.id, item.refillNeeded, item.hiddenFromList)
                    }
                }
            }
            onDone("Bought ${buys.size} item${if (buys.size == 1) "" else "s"}") { buys.forEach { undoBuy(it) } }
        }
    }

    /** From the purchase screen: "these make about 8 meals" sets meals per unit. */
    fun setMealsPerUnit(itemId: Long, mealsPerUnit: Double) {
        viewModelScope.launch {
            val item = dao.item(itemId) ?: return@launch
            dao.update(item.copy(countMeals = true, mealsPerUnit = mealsPerUnit))
        }
    }

    /** Saves an item. For a new one, [startStock] above zero is logged as the starting amount. */
    fun saveItem(item: Item, startStock: Double, replacedPhoto: String, onSaved: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = if (item.id == 0L) {
                val start = if (startStock > 0) {
                    listOf(Event(itemId = 0, type = EventType.ADJUST.name, epochDay = LocalDate.now().toEpochDay(), quantity = startStock, note = "Starting stock"))
                } else {
                    emptyList()
                }
                db.withTransaction { dao.insertItemWithEvents(item, start) }
            } else {
                dao.update(item)
                item.id
            }
            if (replacedPhoto.isNotBlank() && replacedPhoto != item.photoFile) {
                withContext(Dispatchers.IO) { PhotoStore.delete(getApplication(), replacedPhoto) }
            }
            onSaved(id)
        }
    }

    fun deleteItem(item: Item, events: List<Event>) {
        viewModelScope.launch {
            dao.delete(item)
            withContext(Dispatchers.IO) {
                PhotoStore.delete(getApplication(), item.photoFile)
                events.forEach { PhotoStore.delete(getApplication(), it.receiptFile) }
            }
        }
    }

    fun setBuyPriority(item: Item, priority: Int) {
        viewModelScope.launch { dao.setBuyPriority(item.id, priority.coerceIn(0, 2)) }
    }

    fun saveRecipe(recipe: Recipe, onSaved: () -> Unit = {}) {
        viewModelScope.launch {
            if (recipe.id == 0L) dao.insert(recipe) else dao.update(recipe)
            onSaved()
        }
    }

    fun deleteRecipe(recipe: Recipe) {
        viewModelScope.launch { dao.delete(recipe) }
    }

    fun setPlan(recipe: Recipe, day: Long) {
        viewModelScope.launch { dao.setPlanned(recipe.id, day) }
    }

    /** Marks the missing ingredients as needing a refill, so they show on To buy. */
    fun addMissingToBuy(items: List<Item>) {
        viewModelScope.launch { items.forEach { dao.setRefill(it.id, true) } }
    }

    /**
     * Cook a recipe: every ingredient goes down by the amount given (never below zero), solo or shared.
     * A planned meal is ticked off. Undo puts it all back.
     */
    fun cookRecipe(recipe: Recipe, amounts: List<Pair<Item, Double>>, shared: Boolean, onDone: (message: String, undo: () -> Unit) -> Unit) {
        viewModelScope.launch {
            val ids = tapLock.withLock {
                db.withTransaction {
                    amounts.mapNotNull { (item, wanted) ->
                        val amount = Qty.round(minOf(wanted, dao.stockOf(item.id)))
                        if (amount <= 0) return@mapNotNull null
                        val type = if (shared) EventType.SHARED else EventType.USED
                        dao.insert(Event(itemId = item.id, type = type.name, epochDay = LocalDate.now().toEpochDay(), quantity = amount, note = "Cooked ${recipe.name}".take(80)))
                    }
                }
            }
            dao.setPlanned(recipe.id, Recipes.NOT_PLANNED)
            val meals = if (shared) recipe.mealsShared else recipe.mealsAlone
            onDone("Cooked ${recipe.name} · $meals ${if (meals == 1) "meal" else "meals"}${if (shared) ", shared" else ""}") {
                viewModelScope.launch {
                    db.withTransaction { ids.forEach { dao.deleteEvent(it) } }
                    dao.setPlanned(recipe.id, recipe.plannedDay)
                }
            }
        }
    }

    fun setRefillNeeded(item: Item, needed: Boolean) {
        viewModelScope.launch { dao.setRefill(item.id, needed) }
    }

    fun setTheme(name: String) {
        prefs.themeName = name
        ThemeChoice.name = name
    }

    fun setThemeMode(mode: String) {
        prefs.themeMode = mode
        ThemeChoice.mode = mode
    }

    /** One choice for where an item stands on the shopping list, saved in a single step. */
    fun setShoppingStatus(item: Item, status: com.rachitratnammudaliar.kitchtally.domain.ShoppingStatus) {
        viewModelScope.launch {
            val current = dao.item(item.id) ?: return@launch
            dao.update(
                current.copy(
                    refillNeeded = status.refillNeeded, unsure = status.unsure, noRebuy = status.noRebuy,
                    hiddenFromList = if (status.refillNeeded) false else current.hiddenFromList,
                    skipUntil = if (status.refillNeeded) 0L else current.skipUntil,
                ),
            )
        }
    }

    fun setNoRebuy(item: Item, on: Boolean) {
        viewModelScope.launch { dao.setNoRebuy(item.id, on) }
    }

    /** Marks an item as long-lasting (off the weekly bill, tracked on its own), with about how many days one purchase lasts. */
    fun setLongLasting(item: Item, on: Boolean, lastsDays: Int = item.lastsDays) {
        viewModelScope.launch { dao.update((dao.item(item.id) ?: return@launch).copy(longLasting = on, lastsDays = lastsDays.coerceIn(0, 3650))) }
    }

    fun setExpiry(item: Item, epochDay: Long) {
        viewModelScope.launch { dao.update((dao.item(item.id) ?: return@launch).copy(expiryDay = epochDay.coerceAtLeast(0L))) }
    }

    /** Files items sitting in "Other" under the category their name suggests. Returns how many moved. */
    fun tidyCategories(state: PantryState, onDone: (Int) -> Unit) {
        viewModelScope.launch {
            var moved = 0
            state.items.filter { it.category.equals("Other", ignoreCase = true) }.forEach { item ->
                val suggested = Suggestions.forName(item.name) ?: return@forEach
                if (suggested.category.equals("Other", ignoreCase = true)) return@forEach
                dao.update((dao.item(item.id) ?: return@forEach).copy(category = suggested.category, longLasting = item.longLasting || suggested.category == "Health"))
                moved++
            }
            onDone(moved)
        }
    }

    fun setUnsure(item: Item, unsure: Boolean) {
        viewModelScope.launch { dao.setUnsure(item.id, unsure) }
    }

    /** Hides an item from the shopping list until it's bought again, or shows it again. */
    fun setHidden(item: Item, hidden: Boolean) {
        viewModelScope.launch {
            dao.update((dao.item(item.id) ?: return@launch).copy(hiddenFromList = hidden, refillNeeded = if (hidden) false else item.refillNeeded))
        }
    }

    /**
     * − (used) or Shared: takes the item's "uses per tap" amount, never more than is left.
     * [onLogged] gets the event id and the amount, for the Undo message. Nothing happens at zero.
     */
    fun use(item: Item, shared: Boolean, onLogged: (eventId: Long, amount: Double) -> Unit) {
        viewModelScope.launch {
            tapLock.withLock {
                val amount = Pantry.useAmount(item.step, dao.stockOf(item.id))
                if (amount <= 0) return@withLock
                val type = if (shared) EventType.SHARED else EventType.USED
                val id = dao.insert(Event(itemId = item.id, type = type.name, epochDay = LocalDate.now().toEpochDay(), quantity = amount))
                onLogged(id, amount)
            }
        }
    }

    /** What a quick ＋ changed, so Undo can put everything back. */
    data class QuickBuy(val eventId: Long, val amount: Double, val itemId: Long, val wasRefill: Boolean, val wasHidden: Boolean)

    /**
     * The quick ＋: one more (or your usual pack size for kilos and litres), today, at last
     * time's shop and price.
     */
    fun quickBuy(state: PantryState, item: Item, onLogged: (QuickBuy) -> Unit) {
        val entries = state.entries(item.id)
        val amount = Pantry.buyAmount(item.unitValue(), entries, item.packSize)
        val price = Pantry.expectedPriceMinor(item.unitValue(), entries, item.packSize)
        val shop = Pantry.lastPriced(entries)?.shop?.takeIf { it.isNotBlank() } ?: Pantry.lastBought(entries)?.shop ?: ""
        viewModelScope.launch {
            tapLock.withLock {
                val id = dao.insert(
                    Event(itemId = item.id, type = EventType.BOUGHT.name, epochDay = LocalDate.now().toEpochDay(), quantity = amount, priceMinor = price, shop = shop, countsFromDay = buyCountsFrom()),
                )
                dao.clearRefill(item.id)
                onLogged(QuickBuy(id, amount, item.id, item.refillNeeded, item.hiddenFromList))
            }
        }
    }

    enum class Adjust { USED, SHARED, BOUGHT, SET }

    /**
     * The adjust box: use, share or buy any amount, or set the stock to an exact amount.
     * Uses never go below zero. [onDone] gets an Undo action and a message, or nothing if nothing changed.
     */
    fun adjust(state: PantryState, item: Item, action: Adjust, amount: Double, onDone: (message: String, undo: () -> Unit) -> Unit) {
        val unit = item.unitValue()
        val entries = state.entries(item.id)
        viewModelScope.launch {
            tapLock.withLock {
                val stock = dao.stockOf(item.id)
                val today = LocalDate.now().toEpochDay()
                when (action) {
                    Adjust.USED, Adjust.SHARED -> {
                        val q = Qty.round(minOf(amount, stock))
                        if (q <= 0) return@withLock
                        val type = if (action == Adjust.SHARED) EventType.SHARED else EventType.USED
                        val id = dao.insert(Event(itemId = item.id, type = type.name, epochDay = today, quantity = q))
                        onDone("${if (action == Adjust.SHARED) "Shared" else "Used"} ${unit.label(q)}") { undo(id) }
                    }
                    Adjust.BOUGHT -> {
                        if (amount <= 0) return@withLock
                        val shop = Pantry.lastPriced(entries)?.shop?.takeIf { it.isNotBlank() } ?: Pantry.lastBought(entries)?.shop ?: ""
                        val id = dao.insert(
                            Event(itemId = item.id, type = EventType.BOUGHT.name, epochDay = today, quantity = amount, priceMinor = Pantry.priceFor(entries, amount), shop = shop, countsFromDay = buyCountsFrom()),
                        )
                        dao.clearRefill(item.id)
                        onDone("Added ${unit.label(amount)}") { undoBuy(QuickBuy(id, amount, item.id, item.refillNeeded, item.hiddenFromList)) }
                    }
                    Adjust.SET -> {
                        val diff = Qty.round(amount - stock)
                        if (diff == 0.0) return@withLock
                        val id = dao.insert(Event(itemId = item.id, type = EventType.ADJUST.name, epochDay = today, quantity = diff, note = "Counted"))
                        // Topping the stock up means it no longer needs buying.
                        val restocked = diff > 0 && item.refillNeeded
                        if (restocked) dao.clearRefill(item.id)
                        onDone("Set to ${unit.label(amount)}") {
                            undo(id)
                            if (restocked) viewModelScope.launch { dao.item(item.id)?.let { dao.update(it.copy(refillNeeded = true)) } }
                        }
                    }
                }
            }
        }
    }

    /** Saves a quick log (food that isn't a pantry item) for [day]. */
    fun addQuickLog(amountMinor: Long?, tag: QuickTag, note: String, day: LocalDate = LocalDate.now(), onDone: (message: String, undo: () -> Unit) -> Unit) {
        viewModelScope.launch {
            val clean = note.trim().take(60)
            val id = dao.insert(QuickLog(epochDay = day.toEpochDay(), amountMinor = amountMinor, tag = tag.name, note = clean))
            onDone("Logged ${clean.ifBlank { tag.label }}") { viewModelScope.launch { dao.deleteQuickLog(id) } }
        }
    }

    fun updateQuickLog(log: QuickLog) {
        viewModelScope.launch { dao.update(log.copy(note = log.note.trim().take(60))) }
    }

    fun deleteQuickLog(log: QuickLog, onDone: (undo: () -> Unit) -> Unit) {
        viewModelScope.launch {
            dao.deleteQuickLog(log.id)
            onDone { viewModelScope.launch { dao.insert(log.copy(id = 0)) } }
        }
    }

    /** Logs what was heard or typed: a use of [amount] (one tap's worth when null). */
    fun useAmount(state: PantryState, item: Item, amount: Double?, shared: Boolean, onDone: (message: String, undo: () -> Unit) -> Unit) {
        if (amount == null) {
            use(item, shared) { id, q -> onDone("${if (shared) "Shared" else "Used"} ${item.unitValue().label(q)} of ${item.name}") { undo(id) } }
        } else {
            adjust(state, item, if (shared) Adjust.SHARED else Adjust.USED, amount) { m, u -> onDone("$m of ${item.name}", u) }
        }
    }

    /** Logs a purchase that was heard or typed. No amount = the usual amount; no price = the usual price for that amount. */
    fun buyHeard(state: PantryState, item: Item, amount: Double?, priceMinor: Long?, onDone: (message: String, undo: () -> Unit) -> Unit) =
        buy(state, item, amount, priceMinor, null, false, onDone = onDone)

    /**
     * Logs one purchase of any item, on the list or not. No amount = the usual amount; no price = the usual price;
     * no shop = where it was last bought.
     */
    fun buy(
        state: PantryState, item: Item, amount: Double?, priceMinor: Long?, shop: String?, onSale: Boolean,
        free: Boolean = false, valueMinor: Long? = null, brand: String = "", onDone: (message: String, undo: () -> Unit) -> Unit,
    ) {
        val entries = state.entries(item.id)
        val q = amount?.takeIf { it > 0 } ?: Pantry.buyAmount(item.unitValue(), entries, item.packSize)
        // Free things cost nothing: no price, no shop, just what they're worth if you said.
        val price = when { free -> null; onSale -> priceMinor; else -> priceMinor ?: Pantry.priceFor(entries, q) }
        val where = if (free) "" else shop?.trim()?.takeIf { it.isNotEmpty() } ?: Pantry.lastPriced(entries)?.shop?.takeIf { it.isNotBlank() } ?: Pantry.lastBought(entries)?.shop ?: ""
        viewModelScope.launch {
            tapLock.withLock {
                val id = dao.insert(
                    Event(
                        itemId = item.id, type = EventType.BOUGHT.name, epochDay = LocalDate.now().toEpochDay(), quantity = q, priceMinor = price, shop = where.take(30),
                        countsFromDay = buyCountsFrom(), onSale = onSale && !free, free = free, valueMinor = if (free) valueMinor else null, brand = brand.trim().take(30),
                    ),
                )
                dao.clearRefill(item.id)
                onDone("${if (free) "🎁 Got" else "Bought"} ${item.unitValue().label(q)} of ${item.name}${if (free) " for free" else ""}") { undoBuy(QuickBuy(id, q, item.id, item.refillNeeded, item.hiddenFromList)) }
            }
        }
    }

    /** Logs a whole shop trip in one go, all at [shop]. One Undo takes it all back. */
    fun logTrip(state: PantryState, shop: String, lines: List<com.rachitratnammudaliar.kitchtally.domain.TripLine>, free: Boolean = false, onDone: (message: String, undo: () -> Unit) -> Unit) {
        val real = lines.filter { it.amount > 0 && state.item(it.itemId) != null }
        if (real.isEmpty()) return
        viewModelScope.launch {
            val ids = mutableListOf<Long>()
            val before = real.mapNotNull { state.item(it.itemId) }
            db.withTransaction {
                real.forEach { line ->
                    ids += dao.insert(
                        Event(
                            itemId = line.itemId, type = EventType.BOUGHT.name, epochDay = LocalDate.now().toEpochDay(), quantity = line.amount,
                            priceMinor = if (free) null else line.priceMinor, shop = if (free) "" else shop.trim().take(30), countsFromDay = buyCountsFrom(),
                            brand = line.brand.trim().take(30), onSale = line.onSale && !free, free = free, valueMinor = if (free) line.priceMinor else null,
                        ),
                    )
                    dao.clearRefill(line.itemId)
                }
            }
            onDone(if (free) "🎁 Logged ${real.size} free thing${if (real.size == 1) "" else "s"}" else "Logged ${real.size} thing${if (real.size == 1) "" else "s"} from ${shop.ifBlank { "the shop" }}") {
                viewModelScope.launch {
                    db.withTransaction {
                        ids.forEach { dao.deleteEvent(it) }
                        before.forEach { dao.update(it) }
                    }
                }
            }
        }
    }

    /** A new item from just its name, with the category and counting Kitchtally guesses. */
    fun createItem(name: String, onCreated: (Long) -> Unit) {
        val clean = name.trim().take(40)
        if (clean.isEmpty()) return
        val guess = com.rachitratnammudaliar.kitchtally.domain.Suggestions.forName(clean)
        val unit = guess?.unit ?: QtyUnit.PACKET
        viewModelScope.launch {
            val id = db.withTransaction {
                dao.insertItemWithEvents(
                    Item(
                        name = clean.replaceFirstChar { it.uppercase() }, category = guess?.category ?: "Other", unit = unit.name, life = (guess?.life ?: com.rachitratnammudaliar.kitchtally.domain.Life.MEDIUM).name,
                        lowAt = Pantry.defaultLowAt(unit), step = Pantry.defaultStep(unit), packSize = guess?.packSize ?: 0.0, countMeals = false,
                    ),
                    emptyList(),
                )
            }
            onCreated(id)
        }
    }

    private val _kitValues = MutableStateFlow(prefs.kitValues)
    /** What each kit is worth as a whole, if you said. */
    val kitValues: StateFlow<Map<String, Long>> = _kitValues.asStateFlow()

    fun setKitValue(kit: String, minor: Long?) {
        val next = _kitValues.value.toMutableMap().also { if (minor == null) it.remove(kit) else it[kit] = minor }
        prefs.kitValues = next
        _kitValues.value = next
    }

    /**
     * Adds a whole pasted list as items in [kit] (a new or existing kit), each with what you have now.
     * It's stock you already had, so nothing counts as spent; prices are only what each is worth.
     */
    fun addKit(kit: String, category: String, lines: List<com.rachitratnammudaliar.kitchtally.domain.BulkLine>, onDone: (Int) -> Unit) {
        val kitName = kit.trim().take(30)
        if (lines.isEmpty()) return
        viewModelScope.launch {
            val existing = dao.items()
            var added = 0
            db.withTransaction {
                lines.forEach { l ->
                    val same = existing.firstOrNull { it.name.equals(l.name, ignoreCase = true) }
                    val id = if (same != null) {
                        dao.update(same.copy(groupName = kitName.ifEmpty { same.groupName }))
                        same.id
                    } else {
                        dao.insertItemWithEvents(
                            Item(
                                name = l.name, category = category, unit = l.unit.name, life = com.rachitratnammudaliar.kitchtally.domain.Life.LONG.name,
                                lowAt = Pantry.defaultLowAt(l.unit), step = Pantry.defaultStep(l.unit), packSize = 0.0, countMeals = false,
                                groupName = kitName, longLasting = true,
                            ),
                            emptyList(),
                        )
                    }
                    dao.insert(
                        Event(
                            itemId = id, type = EventType.BOUGHT.name, epochDay = LocalDate.now().toEpochDay(), quantity = l.amount,
                            free = true, valueMinor = l.priceMinor, expiryDay = l.expiry?.toEpochDay() ?: 0L, note = "Already had",
                        ),
                    )
                    added++
                }
            }
            onDone(added)
        }
    }

    /**
     * Applies the "Fix with AI" changes you kept, in order, in one go: all of them or none.
     * Amounts are logged as corrections (nothing counts as spent), so Weekly stays right.
     */
    fun applyFix(state: PantryState, steps: List<com.rachitratnammudaliar.kitchtally.domain.AiFix.Step>, onDone: (Int) -> Unit) {
        val ok = steps.filter { it.ok }
        if (ok.isEmpty()) return
        viewModelScope.launch {
            var done = 0
            val deleted = mutableListOf<Item>()
            val stockNow = mutableMapOf<Long, Double>()
            val today = LocalDate.now().toEpochDay()
            db.withTransaction {
                suspend fun byName(name: String?): Item? = name?.let { n -> dao.items().firstOrNull { it.name.equals(n, ignoreCase = true) } }
                ok.forEach { step ->
                    when (val c = step.command) {
                        is com.rachitratnammudaliar.kitchtally.domain.AiFix.Command.SetAmount -> byName(step.item)?.let { i ->
                            val now = stockNow[i.id] ?: state.stock(i.id)
                            val diff = c.amount - now
                            if (kotlin.math.abs(diff) > 1e-9) dao.insert(Event(itemId = i.id, type = EventType.ADJUST.name, epochDay = today, quantity = diff, note = "Fix with AI"))
                            stockNow[i.id] = c.amount; done++
                        }
                        is com.rachitratnammudaliar.kitchtally.domain.AiFix.Command.Used -> byName(step.item)?.let { i ->
                            dao.insert(Event(itemId = i.id, type = EventType.USED.name, epochDay = today, quantity = c.amount, note = "Fix with AI"))
                            stockNow[i.id] = (stockNow[i.id] ?: state.stock(i.id)) - c.amount; done++
                        }
                        is com.rachitratnammudaliar.kitchtally.domain.AiFix.Command.Rename -> byName(step.item)?.let { dao.update(it.copy(name = c.newName)); done++ }
                        is com.rachitratnammudaliar.kitchtally.domain.AiFix.Command.Category -> byName(step.item)?.let { dao.update(it.copy(category = c.category)); done++ }
                        is com.rachitratnammudaliar.kitchtally.domain.AiFix.Command.Note -> byName(step.item)?.let { dao.update(it.copy(notes = c.text)); done++ }
                        is com.rachitratnammudaliar.kitchtally.domain.AiFix.Command.PutInKit -> byName(step.item)?.let { dao.update(it.copy(groupName = c.kit)); done++ }
                        is com.rachitratnammudaliar.kitchtally.domain.AiFix.Command.Hide -> byName(step.item)?.let { dao.update(it.copy(hiddenHome = c.hidden)); done++ }
                        is com.rachitratnammudaliar.kitchtally.domain.AiFix.Command.Delete -> byName(step.item)?.let { dao.delete(it); deleted += it; done++ }
                        is com.rachitratnammudaliar.kitchtally.domain.AiFix.Command.KitValue -> {
                            val name = dao.items().map { it.groupName }.firstOrNull { it.equals(c.kit, ignoreCase = true) } ?: c.kit
                            setKitValue(name, c.minor); done++
                        }
                        is com.rachitratnammudaliar.kitchtally.domain.AiFix.Command.AddToKit -> {
                            val all = dao.items()
                            val kitName = all.map { it.groupName }.firstOrNull { it.equals(c.kit, ignoreCase = true) } ?: c.kit
                            // Same type as the rest of the kit; a new kit counts as Health.
                            val category = all.firstOrNull { it.groupName.equals(kitName, ignoreCase = true) }?.category ?: "Health"
                            val l = c.line
                            val id = dao.insertItemWithEvents(
                                Item(
                                    name = l.name, category = category, unit = l.unit.name, life = com.rachitratnammudaliar.kitchtally.domain.Life.LONG.name,
                                    lowAt = Pantry.defaultLowAt(l.unit), step = Pantry.defaultStep(l.unit), packSize = 0.0, countMeals = false,
                                    groupName = kitName, longLasting = true,
                                ),
                                emptyList(),
                            )
                            dao.insert(Event(itemId = id, type = EventType.BOUGHT.name, epochDay = today, quantity = l.amount, free = true, valueMinor = l.priceMinor, expiryDay = l.expiry?.toEpochDay() ?: 0L, note = "Already had"))
                            done++
                        }
                        null -> Unit
                    }
                }
            }
            withContext(Dispatchers.IO) { deleted.forEach { PhotoStore.delete(getApplication(), it.photoFile) } }
            onDone(done)
        }
    }

    /** Puts items at the front or the end of Pantry, or back in their usual place. */
    fun moveOnHome(items: List<Item>, toFront: Boolean?) {
        viewModelScope.launch {
            val all = dao.items()
            val order = when (toFront) {
                true -> com.rachitratnammudaliar.kitchtally.domain.HomeOrder.front(all.map { it.homeOrder })
                false -> com.rachitratnammudaliar.kitchtally.domain.HomeOrder.end(all.map { it.homeOrder })
                null -> 0
            }
            items.forEach { i -> dao.item(i.id)?.let { dao.update(it.copy(homeOrder = order)) } }
        }
    }

    fun setHiddenHome(items: List<Item>, hidden: Boolean) {
        viewModelScope.launch { items.forEach { i -> dao.item(i.id)?.let { dao.update(it.copy(hiddenHome = hidden)) } } }
    }

    fun setGroup(item: Item, kit: String) {
        viewModelScope.launch { dao.item(item.id)?.let { dao.update(it.copy(groupName = kit.trim().take(30))) } }
    }

    /** A use of one brand (or any, if [brand] is empty). [amount] null = one tap's worth. */
    fun useBrand(item: Item, brand: String, shared: Boolean, amount: Double? = null, onLogged: (eventId: Long, amount: Double) -> Unit) {
        viewModelScope.launch {
            tapLock.withLock {
                val q = Pantry.useAmount(amount ?: item.step, dao.stockOf(item.id))
                if (q <= 0) return@withLock
                val id = dao.insert(Event(itemId = item.id, type = (if (shared) EventType.SHARED else EventType.USED).name, epochDay = LocalDate.now().toEpochDay(), quantity = q, brand = brand.trim().take(30)))
                onLogged(id, q)
            }
        }
    }

    fun linkBarcode(code: String, itemId: Long) {
        viewModelScope.launch { dao.insert(Barcode(code, itemId)) }
    }

    fun unlinkBarcodes(itemId: Long) {
        viewModelScope.launch { dao.deleteBarcodesFor(itemId) }
    }

    fun undoBuy(buy: QuickBuy) {
        viewModelScope.launch {
            dao.deleteEvent(buy.eventId)
            val current = dao.item(buy.itemId) ?: return@launch
            dao.update(current.copy(refillNeeded = buy.wasRefill, hiddenFromList = buy.wasHidden))
        }
    }

    /**
     * Adds a line to the shopping list. If it matches a pantry item's name, that item is marked
     * "refill needed" instead, so it isn't listed twice. Returns through [onAdded] whether a
     * pantry item was used.
     */
    fun addNote(text: String, state: PantryState, onAdded: (matchedItem: Boolean) -> Unit = {}) {
        val clean = text.trim().take(80)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val match = state.items.firstOrNull { it.name.equals(clean, ignoreCase = true) }
            if (match != null) {
                dao.update((dao.item(match.id) ?: match).copy(refillNeeded = true, hiddenFromList = false, unsure = false, noRebuy = false))
            } else {
                dao.insert(ShoppingNote(text = clean))
            }
            onAdded(match != null)
        }
    }

    fun deleteNote(note: ShoppingNote) {
        viewModelScope.launch { dao.deleteNote(note.id) }
    }

    fun restoreNote(note: ShoppingNote) {
        viewModelScope.launch { dao.insert(note.copy(id = 0)) }
    }

    /** Logs a quick change and returns its id through [onLogged], so it can be undone. */
    fun log(itemId: Long, type: EventType, quantity: Double = 1.0, priceMinor: Long? = null, shop: String = "", onLogged: (Long) -> Unit = {}) {
        viewModelScope.launch {
            val id = dao.insert(
                Event(itemId = itemId, type = type.name, epochDay = LocalDate.now().toEpochDay(), quantity = quantity, priceMinor = priceMinor, shop = shop, countsFromDay = if (type == EventType.BOUGHT) buyCountsFrom() else null),
            )
            if (type == EventType.BOUGHT) dao.clearRefill(itemId)
            onLogged(id)
        }
    }

    fun saveEvent(event: Event, replacedReceipt: String) {
        viewModelScope.launch {
            if (event.id == 0L) dao.insert(event) else dao.update(event)
            if (event.typeValue() == EventType.BOUGHT) dao.clearRefill(event.itemId)
            if (replacedReceipt.isNotBlank() && replacedReceipt != event.receiptFile) {
                withContext(Dispatchers.IO) { PhotoStore.delete(getApplication(), replacedReceipt) }
            }
        }
    }

    fun deleteEvent(event: Event) {
        viewModelScope.launch {
            dao.deleteEvent(event.id)
            withContext(Dispatchers.IO) { PhotoStore.delete(getApplication(), event.receiptFile) }
        }
    }

    /** Delete one logged entry (a use or a purchase). [onUndo] brings it back exactly as it was. */
    fun removeEvent(event: Event, onDone: (undo: () -> Unit) -> Unit) {
        viewModelScope.launch {
            dao.deleteEvent(event.id)
            onDone { viewModelScope.launch { dao.insert(event) } }
        }
    }

    /** Fix one logged entry on the spot: its amount, and for a purchase its price. */
    fun editEvent(event: Event, quantity: Double, priceMinor: Long?, onDone: (undo: () -> Unit) -> Unit) {
        viewModelScope.launch {
            dao.update(when {
                event.type != "BOUGHT" -> event.copy(quantity = quantity)
                event.free -> event.copy(quantity = quantity, priceMinor = null, valueMinor = priceMinor)
                else -> event.copy(quantity = quantity, priceMinor = priceMinor)
            })
            onDone { viewModelScope.launch { dao.update(event) } }
        }
    }

    fun undo(eventId: Long) {
        viewModelScope.launch { dao.deleteEvent(eventId) }
    }

    suspend fun savePhoto(uri: Uri): String = withContext(Dispatchers.IO) { PhotoStore.save(getApplication(), uri) }

    fun discardPhoto(name: String) {
        viewModelScope.launch(Dispatchers.IO) { PhotoStore.delete(getApplication(), name) }
    }

    private suspend fun snapshot(): String = db.withTransaction {
        Backup.encode(dao.items(), dao.events(), dao.notes(), dao.recipes(), _dishes.value, _plannedMeals.value, _weekPlan.value, dao.quickLogs(), dao.barcodes(), prefs.kitValues)
    }

    private fun dailyFile(day: LocalDate) = java.io.File(getApplication<Application>().noBackupFilesDir, "daily-${day.dayOfWeek.value}.json")

    fun dailyCopies(): List<java.io.File> = (0L..6L).map { dailyFile(LocalDate.now().minusDays(it)) }
        .filter { it.isFile }.sortedByDescending { it.lastModified() }

    private suspend fun dailyCopy() = withContext(Dispatchers.IO) {
        val day = LocalDate.now()
        val f = dailyFile(day)
        if (f.exists() && java.time.Instant.ofEpochMilli(f.lastModified()).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == day) return@withContext
        val text = snapshot()
        if (Backup.decode(text).items.isEmpty()) return@withContext
        val file = android.util.AtomicFile(f)
        val stream = file.startWrite()
        try {
            stream.write(text.toByteArray())
            file.finishWrite(stream)
        } catch (e: Exception) {
            file.failWrite(stream)
            throw e
        }
    }

    private fun safetyFile() = java.io.File(getApplication<Application>().noBackupFilesDir, "before-import.json")

    suspend fun exportTo(uri: Uri): Int = withContext(Dispatchers.IO) {
        val text = snapshot()
        val items = Backup.decode(text).items
        getApplication<Application>().contentResolver.openOutputStream(uri, "wt")?.use { it.write(text.toByteArray()) }
            ?: throw IllegalStateException("Couldn't write the file")
        prefs.lastBackupDay = LocalDate.now().toEpochDay()
        _backupTick.value++
        items.size
    }

    data class Preview(val contents: Backup.Contents, val matches: Int)

    suspend fun previewImport(uri: Uri?): Preview = withContext(Dispatchers.IO) {
        val stream = if (uri == null) safetyFile().inputStream() else
            requireNotNull(getApplication<Application>().contentResolver.openInputStream(uri))
        val text = stream.bufferedReader().use { reader ->
            val buffer = CharArray(8192)
            buildString {
                while (true) {
                    val n = reader.read(buffer)
                    if (n < 0) break
                    require(length + n <= 16_000_000) { "Backup too large for this importer" }
                    append(buffer,0,n)
                }
            }
        }
        val contents = Backup.decode(text)
        val names = dao.items().map { it.name.trim().lowercase() }.toSet()
        Preview(contents,contents.items.count { it.name.trim().lowercase() in names })
    }

    suspend fun exportSafety(uri: Uri, daily: java.io.File? = null) = withContext(Dispatchers.IO) {
        val data = (daily ?: safetyFile()).readText()
        Backup.decode(data)
        requireNotNull(getApplication<Application>().contentResolver.openOutputStream(uri,"wt")).use { it.write(data.toByteArray()) }
    }

    fun hasSafety() = safetyFile().isFile

    suspend fun importPreview(preview: Preview): Int = withContext(Dispatchers.IO) {
        val contents = preview.contents
        val before = snapshot()
        Backup.decode(before)
        val safe = android.util.AtomicFile(safetyFile())
        val stream = safe.startWrite()
        try {
            stream.write(before.toByteArray())
            safe.finishWrite(stream)
        } catch (e: Exception) {
            safe.failWrite(stream)
            throw e
        }
        val newIds = mutableMapOf<Long, Long>()
        db.withTransaction {
            contents.items.forEach { item ->
                val events = contents.events.filter { it.itemId == item.id }
                newIds[item.id] = dao.insertItemWithEvents(item.copy(id = 0), events)
            }
            contents.notes.forEach { dao.insert(it.copy(id = 0)) }
            contents.quickLogs.forEach { dao.insert(it.copy(id = 0)) }
            contents.barcodes.forEach { b -> newIds[b.itemId]?.let { dao.insert(b.copy(itemId = it)) } }

            contents.recipes.forEach { r ->
                val lines = r.lineList().mapNotNull { l -> newIds[l.itemId]?.let { l.copy(itemId = it) } }
                dao.insert(r.copy(id = 0, lines = encodeLines(lines)))
            }
        }
        if (contents.kitValues.isNotEmpty()) {
            val mergedValues = contents.kitValues + prefs.kitValues
            prefs.kitValues = mergedValues
            _kitValues.value = mergedValues
        }
        // Dishes, planned meals and the week agenda point at items by id, so they follow the new ids.
        if (contents.dishes.isNotEmpty()) {
            val dishIds = mutableMapOf<Long, Long>()
            var all = _dishes.value
            contents.dishes.forEach { d ->
                val id = MealPlan.nextId(all)
                dishIds[d.id] = id
                val ing = d.ingredients.mapNotNull { newIds[it] }
                all = all + Dish(id, d.name, ing, d.optional.mapNotNull { newIds[it] }.toSet(), "", d.meals)
            }
            prefs.dishesText = MealPlan.encodeDishes(all)
            _dishes.value = all
            val meals = _plannedMeals.value + contents.meals.mapNotNull { m -> dishIds[m.dishId]?.let { m.copy(dishId = it) } }
            prefs.plannedMealsText = MealPlan.encodePlan(meals)
            _plannedMeals.value = meals
        }
        if (contents.weekPlan.isNotEmpty()) {
            val plan = contents.weekPlan.mapValues { (_, ids) -> ids.mapNotNull { newIds[it] } }.filterValues { it.isNotEmpty() }
            val merged = (_weekPlan.value.keys + plan.keys).associateWith { ((_weekPlan.value[it].orEmpty()) + (plan[it].orEmpty())).distinct() }
            prefs.weekPlan = WeekPlan.encode(merged)
            _weekPlan.value = merged
        }
        contents.items.size
    }

    /** Sample data for screenshots (debug builds only). */
    fun seedDemo() {
        viewModelScope.launch {
            if (dao.count() > 0) return@launch
            val t = LocalDate.now()
            fun ev(type: EventType, daysAgo: Long, qty: Double = 1.0, price: Long? = null, shop: String = "") =
                Event(itemId = 0, type = type.name, epochDay = t.minusDays(daysAgo).toEpochDay(), quantity = qty, priceMinor = price, shop = shop)
            val b = EventType.BOUGHT
            val u = EventType.USED
            val s = EventType.SHARED
            suspend fun add(
                name: String, category: String, unit: QtyUnit, life: Life, vararg events: Event,
                lowAt: Double = Pantry.defaultLowAt(unit), refill: Boolean = false, meals: Double = 0.0, pack: Double = 0.0,
                step: Double = Pantry.defaultStep(unit), unsure: Boolean = false, lowInMeals: Boolean = false,
            ) {
                db.withTransaction {
                    dao.insertItemWithEvents(
                        Item(
                            name = name, category = category, unit = unit.name, life = life.name, lowAt = lowAt, refillNeeded = refill, step = step,
                            packSize = pack, countMeals = meals > 0, mealsPerUnit = meals, unsure = unsure, lowInMeals = lowInMeals,
                        ),
                        events.toList(),
                    )
                }
            }
            add("Bread", "Bread & bakery", QtyUnit.LEVEL, Life.SHORT,
                ev(b, 6, 1.0, 129, "IKI"), ev(u, 5, 0.25), ev(u, 4, 0.25), ev(u, 3, 0.5), ev(b, 2, 1.0, 129, "IKI"), ev(u, 1, 0.25), ev(u, 0, 0.5))
            add("Milk", "Dairy & eggs", QtyUnit.LEVEL, Life.SHORT,
                ev(b, 3, 1.0, 99, "Maxima"), ev(u, 2, 0.25), ev(u, 0, 0.25))
            add("Face cream", "Personal care", QtyUnit.PIECE, Life.LONG,
                ev(b, 2, 1.0, 1290, "Maxima"), ev(u, 1, 0.25))
            add("Dishwashing liquid", "Household", QtyUnit.LEVEL, Life.LONG,
                ev(b, 3, 1.0, 199, "IKI"), ev(u, 0, 0.1))
            add("Basmati rice", "Staples", QtyUnit.KG, Life.LONG,
                ev(b, 20, 5.0, 1245, "Maxima"), ev(u, 15, 0.5), ev(u, 10, 0.5), ev(s, 4, 1.0), ev(u, 2, 0.5), meals = 6.0, step = 0.25)
            add("Atta", "Staples", QtyUnit.KG, Life.LONG,
                ev(b, 25, 5.0, 899, "Lidl"), ev(u, 18), ev(u, 9), ev(s, 4))
            add("Tomatoes", "Vegetables", QtyUnit.PIECE, Life.MEDIUM,
                ev(b, 6, 6.0, 249, "Lidl"), ev(u, 4, 2.0), ev(s, 2, 1.0), meals = 0.5)
            add("Red onion", "Vegetables", QtyUnit.PIECE, Life.MEDIUM,
                ev(b, 9, 5.0, 138, "Norfa"), ev(b, 2, 5.0, 129, "Lidl"), ev(u, 6, 2.0), ev(u, 1, 3.0), meals = 1.6)
            add("Spaghetti", "Staples", QtyUnit.PACKET, Life.LONG,
                ev(b, 16, 2.0, 158, "Rimi"), ev(u, 12, 0.5), ev(s, 5, 0.5), meals = 4.0, step = 0.25)
            add("Eggs", "Dairy & eggs", QtyUnit.PIECE, Life.MEDIUM,
                ev(b, 5, 10.0, 289, "IKI"), ev(u, 3, 2.0), ev(s, 1, 2.0), lowAt = 3.0, pack = 10.0, meals = 0.5, step = 2.0)
            add("Chicken", "Meat & protein", QtyUnit.PACKET, Life.SHORT,
                ev(b, 4, 1.0, 449, "Maxima"), ev(u, 2, 0.34), ev(s, 1, 0.33), meals = 3.0, lowAt = 2.0, lowInMeals = true)
            add("Sunflower oil", "Staples", QtyUnit.LEVEL, Life.LONG,
                ev(b, 30, 1.0, 239, "Lidl"), ev(u, 20, 0.4), ev(u, 10, 0.4), ev(u, 2, 0.1), lowAt = 0.1, step = 0.05)
            add("Frozen veggie mix", "Vegetables", QtyUnit.LEVEL, Life.MEDIUM,
                ev(b, 3, 1.0, 199, "IKI"), ev(u, 1, 0.2), meals = 4.0)
            add("Body wash", "Personal care", QtyUnit.LEVEL, Life.LONG, ev(b, 30, 1.0, 199, "Pepco"), ev(u, 10, 0.5), refill = true)
            add("Dishwashing liquid", "Household", QtyUnit.LEVEL, Life.LONG, ev(b, 40, 1.0, 149, "Maxima"), ev(u, 1, 0.25))
            add("Instant noodles", "Staples", QtyUnit.PACKET, Life.LONG,
                ev(b, 20, 5.0, 295, "Maxima"), ev(u, 15, 2.0), ev(u, 8, 2.0), ev(u, 3), unsure = true)
            // Two sample recipes, one you can cook and one that's planned and missing something.
            val byName = dao.items().associateBy { it.name }
            fun line(name: String, needed: Boolean, amount: Double) = byName[name]?.let { RecipeLine(it.id, needed, amount) }
            dao.insert(Recipe(name = "Spaghetti with tomatoes", lines = encodeLines(listOfNotNull(line("Spaghetti", true, 0.25), line("Tomatoes", true, 2.0), line("Red onion", false, 1.0)))))
            dao.insert(Recipe(name = "Chicken rice", lines = encodeLines(listOfNotNull(line("Chicken", true, 0.5), line("Basmati rice", true, 0.3), line("Face cream", false, 0.0))), plannedDay = Recipes.ANY_DAY))
            dao.insert(QuickLog(epochDay = t.toEpochDay(), amountMinor = 650, tag = QuickTag.EATING_OUT.name, note = "Kebab after class"))
            dao.insert(QuickLog(epochDay = t.minusDays(1).toEpochDay(), amountMinor = 180, tag = QuickTag.SNACK.name, note = "Chocolate bar"))
            dao.insert(ShoppingNote(text = "Birthday candles"))
            dao.insert(ShoppingNote(text = "Aluminium foil"))
        }
    }
}

