@file:OptIn(ExperimentalMaterial3Api::class)

package com.rachitratnammudaliar.kitchtally.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.rachitratnammudaliar.kitchtally.data.Item
import com.rachitratnammudaliar.kitchtally.data.Event
import com.rachitratnammudaliar.kitchtally.data.toEntry
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import com.rachitratnammudaliar.kitchtally.data.lifeValue
import com.rachitratnammudaliar.kitchtally.data.counting
import com.rachitratnammudaliar.kitchtally.data.unitValue
import com.rachitratnammudaliar.kitchtally.domain.Categories
import com.rachitratnammudaliar.kitchtally.domain.Expiry
import com.rachitratnammudaliar.kitchtally.domain.LongLasting
import com.rachitratnammudaliar.kitchtally.domain.Meals
import com.rachitratnammudaliar.kitchtally.domain.EventType
import com.rachitratnammudaliar.kitchtally.domain.Money
import com.rachitratnammudaliar.kitchtally.domain.Pantry
import com.rachitratnammudaliar.kitchtally.domain.Recipes
import com.rachitratnammudaliar.kitchtally.domain.Qty
import com.rachitratnammudaliar.kitchtally.domain.StockStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime

/* ============================ Presentation ============================ */

/** "2 packets left", "Out", "0.5 kg left", "80% left", "Full". */
fun stockLabel(item: Item, stock: Double): String =
    if (stock <= 0) "Out" else item.unitValue().leftLabel(stock)

/** "about 6 meals", or null if this item doesn't count meals or they aren't set yet. */
fun mealsText(item: Item, stock: Double): String? =
    if (item.countMeals && item.mealsPerUnit > 0 && stock > 0) Meals.label(Meals.left(stock, item.mealsPerUnit)) else null

/**
 * The second line under an item. Almost out comes first; then meals left; then freshness, days
 * left, or when it was last bought.
 */
fun detailLine(item: Item, state: PantryState, today: LocalDate): String {
    val entries = state.entries(item.id)
    val stock = Pantry.stock(entries)
    val status = Pantry.status(entries, item.counting(), today)
    val meals = mealsText(item, stock)
    val listed = if (onShoppingList(item, state, today)) " · on your To buy list" else ""
    if (stock > 0 && status == StockStatus.LAST) return "Last meal left$listed"
    if (stock > 0 && status == StockStatus.LOW) return listOfNotNull(meals?.replaceFirstChar { it.uppercase() }, if (meals == null) "Almost out" else "almost out").joinToString(" · ") + listed
    val last = Pantry.lastBought(entries)
    val rest = when {
        Pantry.checkFreshness(entries, item.lifeValue(), today) && last != null -> "bought ${Pantry.daysAgoLabel(last.date, today)} · check it's fresh"
        stock > 0 && !item.unitValue().isLevel && meals == null && Pantry.daysLeft(entries, today) != null -> when (val left = Pantry.daysLeft(entries, today)) {
            0L -> "likely runs out today"
            1L -> "about 1 day left"
            else -> "about $left days left"
        }
        last != null -> "bought ${Pantry.daysAgoLabel(last.date, today)}" + if (last.shop.isNotBlank()) " at ${last.shop}" else ""
        else -> "not bought yet"
    }
    return listOfNotNull(meals, rest).joinToString(" · ").replaceFirstChar { it.uppercase() }
}

/** The To buy list as plain text, grouped by shop, for WhatsApp and the like. */
fun shoppingText(state: PantryState, today: LocalDate): String {
    val planned = plannedNeeds(state)
    val list = state.items.filter { onShoppingList(it, state, today) && it.id !in planned.map { n -> n.item.id } }
    val byShop = list.groupBy { Pantry.lastShop(state.entries(it.id)) }
    return buildString {
        append("Shopping list")
        if (planned.isNotEmpty()) {
            append("\n\nFor planned meals")
            planned.forEach { n ->
                val amount = Pantry.buyAmount(n.item.unitValue(), state.entries(n.item.id), n.item.packSize)
                append("\n• ").append(n.item.name).append(" (").append(n.item.unitValue().label(amount)).append(") for ").append(n.recipes.joinToString { it.name })
            }
        }
        shopOrder(byShop.keys).forEach { shop ->
            append("\n\n").append(shop.ifEmpty { "Anywhere" })
            byShop[shop].orEmpty().sortedBy { it.name.lowercase() }.forEach { item ->
                val amount = Pantry.buyAmount(item.unitValue(), state.entries(item.id), item.packSize)
                append("\n• ").append(item.name).append(" (").append(item.unitValue().label(amount)).append(")")
            }
        }
        if (state.notes.isNotEmpty()) {
            append("\n\nAlso need")
            state.notes.forEach { append("\n• ").append(it.text) }
        }
    }
}

/** Shops alphabetically, with "no shop" (empty) last. */
fun shopOrder(shops: Collection<String>): List<String> =
    shops.filter { it.isNotEmpty() }.distinct().sortedBy { it.lowercase() } + listOfNotNull("".takeIf { it in shops })

/** On the list when marked, out or running low, unless hidden until it's bought again. */
fun onShoppingList(item: Item, state: PantryState, today: LocalDate): Boolean =
    needsBuying(item, state, today) && !restingFromList(item, today)

/** Would be on the list, ignoring any skip or weekend rest. */
private fun needsBuying(item: Item, state: PantryState, today: LocalDate): Boolean =
    !item.unsure && !item.noRebuy && (item.refillNeeded || (!item.hiddenFromList && Pantry.status(state.entries(item.id), item.counting(), today) != StockStatus.OK))

/** Skipping it for now, or a weekend treat before Thursday: it waits in its own section on To buy. */
fun Item.skipping(today: LocalDate): Boolean = skipUntil > today.toEpochDay()

private fun restingFromList(item: Item, today: LocalDate): Boolean =
    item.skipping(today) || weekendTreatRest(item, today)

/** Chocolates, soda and the like only come up from Thursday, unless you marked them as needing a refill. */
fun weekendTreatRest(item: Item, today: LocalDate): Boolean =
    Categories.isWeekendTreat(item.category) && !item.refillNeeded && today.dayOfWeek in listOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY)

/** Out or low, but you're skipping it (or it's a weekend treat before Thursday). */
fun skippedFromList(item: Item, state: PantryState, today: LocalDate): Boolean =
    needsBuying(item, state, today) && restingFromList(item, today)

const val UNSURE_GROUP = "🤔  Not sure to buy again"
const val NOREBUY_GROUP = "🚫  No need to buy again"
const val LONG_GROUP = "🪥  Long-lasting"
const val LOW_CHIP = "@low"
const val EXPIRING_CHIP = "@expiring"

/** Preset categories in order, then the user's own alphabetically. */
fun orderedCategories(used: List<String>): List<String> {
    val custom = used.filter { u -> Categories.presets.none { it.equals(u, ignoreCase = true) } }.distinctBy { it.lowercase() }.sortedBy { it.lowercase() }
    return Categories.presets.filter { p -> used.any { it.equals(p, ignoreCase = true) } } + custom
}

/** Shows an Undo snackbar for a quick action. */
fun CoroutineScope.undoSnackbar(host: SnackbarHostState, message: String, onUndo: () -> Unit) = undoSnackbar(host, message, false, onUndo)

/** Same, held up longer: for deletes, where there's more to lose. */
fun CoroutineScope.undoSnackbar(host: SnackbarHostState, message: String, long: Boolean, onUndo: () -> Unit) {
    launch {
        host.currentSnackbarData?.dismiss()
        val result = host.showSnackbar(message, actionLabel = "Undo", duration = if (long) SnackbarDuration.Long else SnackbarDuration.Short)
        if (result == SnackbarResult.ActionPerformed) onUndo()
    }
}

/* ============================ Navigation ============================ */

/**
 * @param startScreen "pantry", "shopping", "week", "settings", "item:ID", "edit:ID", "buy:ITEM" or
 * "buy:ITEM:EVENT". Only debug builds pass anything other than "pantry" (used for screenshots).
 */
@Composable
fun KitchtallyRoot(
    startScreen: String = "pantry",
    demo: Boolean = false,
    openRequest: String? = null,
    onOpened: () -> Unit = {},
    vm: PantryViewModel = viewModel(),
) {
    var route by rememberSaveable { mutableStateOf(if (startScreen in listOf("trip", "buyany", "voice", "log", "free") || startScreen.startsWith("scan:")) "main" else startScreen) }
    var tab by rememberSaveable {
        mutableStateOf(
            when {
                startScreen in listOf("shopping", "week", "recipes", "inventory") -> startScreen
                startScreen in listOf("trip", "buyany", "free") || startScreen.startsWith("scan:") -> "shopping"
                else -> "pantry"
            },
        )
    }
    /** Debug screenshots can open the Cook box or an item's adjust box straight away. */
    val openCook = startScreen == "cook"
    val openAdjust = when {
        startScreen.startsWith("adjust:") -> startScreen.removePrefix("adjust:").toLongOrNull() ?: 0L
        startScreen == "kit" -> -2L
        startScreen == "addmany" -> -3L
        startScreen == "aifix" -> -4L
        else -> 0L
    }
    /** Debug screenshots can open the Log box with a sentence already heard: "log:ate 2 eggs". */
    val openLog = if (startScreen.startsWith("log:")) startScreen.removePrefix("log:").ifBlank { " " } else null
    /** Something to open straight away: from the widget ("voice", "log") or, in debug builds, "buyany", "trip", "scan:CODE". */
    var action by rememberSaveable { mutableStateOf(startScreen.takeIf { it in listOf("voice", "log", "buyany", "trip", "free") || it.startsWith("scan:") }) }
    LaunchedEffect(openRequest) {
        if (openRequest == "shopping") {
            tab = "shopping"
            route = "shopping"
        }
        if (openRequest == "voice" || openRequest == "log") {
            route = tab
            action = openRequest
        }
        if (openRequest != null) onOpened()
    }
    /** Where the purchase screen returns to. */
    var back by rememberSaveable { mutableStateOf("") }
    /** Items ticked on the To buy list; kept while you open an item or a purchase mid-shop. */
    var ticked by rememberSaveable { mutableStateOf(listOf<Long>()) }

    var today by remember { mutableStateOf(LocalDate.now()) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) today = LocalDate.now() }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    LaunchedEffect(today) {
        val now = LocalDateTime.now()
        delay(Duration.between(now, now.toLocalDate().plusDays(1).atStartOfDay()).toMillis() + 1_000)
        today = LocalDate.now()
    }
    LaunchedEffect(Unit) { if (demo) vm.seedDemo() }

    val state by vm.state.collectAsStateWithLifecycle()
    val currency by vm.currency.collectAsStateWithLifecycle()
    val parts = route.split(":")
    val id1 = parts.getOrNull(1)?.toLongOrNull() ?: 0L
    val id2 = parts.getOrNull(2)?.toLongOrNull() ?: 0L

    BackHandler(enabled = route != tab) {
        route = when (parts[0]) {
            "edit" -> if (id1 != 0L) "item:$id1" else tab
            "buy" -> back.ifEmpty { "item:$id1" }
            else -> tab
        }
    }

    when (parts[0]) {
        "item" -> ItemScreen(
            vm = vm, state = state, id = id1, today = today, currency = currency,
            onBack = { route = tab },
            onEdit = { route = "edit:$id1" },
            onBuy = { eventId -> back = "item:$id1"; route = "buy:$id1:$eventId" },
        )
        "edit" -> EditItemScreen(
            vm = vm, state = state, id = id1,
            onDone = { savedId -> route = if (savedId != 0L) "item:$savedId" else tab },
        )
        "buy" -> PurchaseScreen(
            vm = vm, state = state, itemId = id1, eventId = id2, today = today, currency = currency,
            onDone = { route = back.ifEmpty { "item:$id1" } },
        )
        "settings" -> SettingsScreen(vm = vm, currency = currency, onBack = { route = tab })
        "plan" -> PlanScreen(vm = vm, state = state, today = today, currency = currency, onBack = { route = tab }, onOpen = { route = "item:$it" }, onAdd = { route = "edit:0" }, onAgenda = { route = "agenda" }, onShopping = { tab = "shopping"; route = "shopping" })
        "agenda" -> WeekAgendaScreen(vm = vm, state = state, today = today, onBack = { route = tab })
        "recipe" -> EditRecipeScreen(vm = vm, state = state, id = id1, today = today, onDone = { route = tab })
        else -> MainTabs(
            vm = vm, state = state, tabIn = tab, today = today, currency = currency,
            onTab = { tab = it; route = it },
            onOpen = { route = "item:$it" },
            onAdd = { route = "edit:0" },
            onBuy = { back = tab; route = "buy:$it:0" },
            onSettings = { route = "settings" },
            onAgenda = { route = "agenda" },
            onPlan = { route = "plan" },
            onEditRecipe = { route = "recipe:$it" },
            openCook = openCook,
            openAdjust = openAdjust,
            openLog = if (action == "log") " " else openLog,
            action = action,
            onActionDone = { action = null },
            ticked = ticked,
            onTicked = { ticked = it },
        )
    }
}

@Composable
private fun MainTabs(
    vm: PantryViewModel,
    state: PantryState?,
    tabIn: String,
    today: LocalDate,
    currency: String,
    onTab: (String) -> Unit,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    onBuy: (Long) -> Unit,
    onSettings: () -> Unit,
    onAgenda: () -> Unit = {},
    onPlan: () -> Unit = {},
    onEditRecipe: (Long) -> Unit = {},
    openCook: Boolean = false,
    openAdjust: Long = 0L,
    openLog: String? = null,
    action: String? = null,
    onActionDone: () -> Unit = {},
    ticked: List<Long> = emptyList(),
    onTicked: (List<Long>) -> Unit = {},
) {
    val context = LocalContext.current
    val snackbar = remember { SnackbarHostState() }
    var logOpen by rememberSaveable { mutableStateOf(openLog != null) }
    var logThrow by rememberSaveable { mutableStateOf(false) }
    var heard by rememberSaveable { mutableStateOf(openLog?.trim().orEmpty()) }
    var voiceMissing by rememberSaveable { mutableStateOf(false) }
    var buyOpen by rememberSaveable { mutableStateOf(false) }
    var buyPreset by rememberSaveable { mutableStateOf(0L) }
    var buyCode by rememberSaveable { mutableStateOf<String?>(null) }
    var tripOpen by rememberSaveable { mutableStateOf(false) }
    var tripFree by rememberSaveable { mutableStateOf(false) }
    fun openBuy(s: Scanned?) {
        buyPreset = (s as? Scanned.Known)?.itemId ?: 0L
        buyCode = (s as? Scanned.New)?.code
        buyOpen = true
    }
    val scan = rememberBarcodeScan(state, snackbar) { openBuy(it) }
    LaunchedEffect(action, state != null) {
        val a = action ?: return@LaunchedEffect
        if (state == null) return@LaunchedEffect
        when {
            a == "log" -> logOpen = true
            a == "buyany" -> openBuy(null)
            a == "trip" -> { tripFree = false; tripOpen = true }
            a == "free" -> { tripFree = true; tripOpen = true }
            a.startsWith("scan:") -> when (val read = com.rachitratnammudaliar.kitchtally.domain.Barcodes.read(a.removePrefix("scan:"))) {
                is com.rachitratnammudaliar.kitchtally.domain.Barcodes.Read.Product ->
                    openBuy(state.itemForCode(read.code)?.let { Scanned.Known(it.id) } ?: Scanned.New(read.code))
                else -> snackbar.showSnackbar(if (read is com.rachitratnammudaliar.kitchtally.domain.Barcodes.Read.Weighed) "That's the shop's weighing label. It changes every time, so pick the item instead." else "That isn't a product barcode. Try the one with numbers under it.", duration = SnackbarDuration.Long)
            }
        }
        onActionDone()
    }
    val scope = rememberCoroutineScope()
    val cookingOn by vm.cookingOn.collectAsStateWithLifecycle()
    val tab = if (tabIn == "recipes" && !cookingOn) "pantry" else tabIn
    val toBuy = state?.let { toBuyCount(it, today) } ?: 0
    var cooking by rememberSaveable { mutableStateOf(openCook) }
    var weekMenu by remember { mutableStateOf(false) }
    var confirmStart by rememberSaveable { mutableStateOf("") }
    val tickedNow = state?.let { s -> val planned = plannedNeeds(s).map { it.item.id }.toSet(); ticked.filter { id -> s.item(id)?.let { onShoppingList(it, s, today) || id in planned } == true } }.orEmpty()

    if (confirmStart.isNotEmpty()) {
        val month = confirmStart == "month"
        AlertDialog(
            onDismissRequest = { confirmStart = "" },
            title = { Text(if (month) "Start a new month?" else "Start a new week?") },
            text = { Text("From this moment, what you used earlier no longer counts in Used this week or in the cost. Purchases from today still count. Nothing is deleted, and you can undo it.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmStart = ""
                    if (month) {
                        val old = vm.startNewMonth(today)
                        scope.undoSnackbar(snackbar, "New month and week started") { vm.setWeekAnchor(old.first); vm.setMonthAnchor(old.second) }
                    } else {
                        val old = vm.startNewWeek(today)
                        scope.undoSnackbar(snackbar, "New week started") { vm.setWeekAnchor(old) }
                    }
                }) { Text("Start") }
            },
            dismissButton = { TextButton(onClick = { confirmStart = "" }) { Text("Cancel") } },
        )
    }
    if (buyOpen && state != null) {
        BuyDialog(vm, state, currency, snackbar, today, presetItemId = buyPreset, newCode = buyCode, onScan = { buyOpen = false; scan() }, onDismiss = { buyOpen = false; buyPreset = 0L; buyCode = null })
    }
    if (tripOpen && state != null) {
        ShopTripDialog(vm, state, currency, snackbar, today, startFree = tripFree) { tripOpen = false; tripFree = false }
    }
    if (logOpen && state != null) {
        LogDialog(vm, state, currency, snackbar, heard, voiceMissing, onMic = null, startThrow = logThrow, onDismiss = { logOpen = false; logThrow = false; heard = ""; voiceMissing = false })
    }
    if (cooking && state != null) {
        CookDialog(state, onDismiss = { cooking = false }) { chosen, shared ->
            cooking = false
            vm.cook(chosen, shared) { message, undo -> scope.undoSnackbar(snackbar, message, undo) }
        }
    }
    Scaffold(
        topBar = {
          Column {
            TopAppBar(
                title = {
                    Text(
                        when (tab) {
                            "shopping" -> "Shopping list"
                            "week" -> "This week"
                            "recipes" -> "Recipes"
                            "inventory" -> "Inventory"
                            else -> "Kitchtally"
                        },
                        fontWeight = FontWeight.SemiBold,
                    )
                },
                actions = {
                    if (tab == "shopping" && state != null && toBuy + state.notes.size > 0) {
                        IconButton(onClick = {
                            val send = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, shoppingText(state, today))
                            runCatching { context.startActivity(Intent.createChooser(send, "Share shopping list")) }
                        }) { Icon(Icons.Default.Share, contentDescription = "Share list") }
                    }
                    if (tab == "week") {
                        Box {
                            IconButton(onClick = { weekMenu = true }) { Icon(Icons.Default.MoreVert, contentDescription = "More") }
                            DropdownMenu(expanded = weekMenu, onDismissRequest = { weekMenu = false }) {
                                DropdownMenuItem(text = { Text("Start new week") }, onClick = { weekMenu = false; confirmStart = "week" })
                                DropdownMenuItem(text = { Text("Start new month") }, onClick = { weekMenu = false; confirmStart = "month" })
                            }
                        }
                    }
                    IconButton(onClick = onSettings) { Icon(Icons.Default.Settings, contentDescription = "Settings") }
                },
            )
          }
        },
        bottomBar = {
            NavigationBar {
                NavigationBarItem(selected = tab == "pantry", onClick = { onTab("pantry") }, icon = { Icon(Icons.Default.Home, null) }, label = { Text("Pantry") })
                if (cookingOn) NavigationBarItem(selected = tab == "recipes", onClick = { onTab("recipes") }, icon = { Text("🍲") }, label = { Text("Recipes") })
                NavigationBarItem(selected = tab == "inventory", onClick = { onTab("inventory") }, icon = { Text("📦") }, label = { Text("Inventory") })
                NavigationBarItem(
                    selected = tab == "shopping",
                    onClick = { onTab("shopping") },
                    icon = {
                        BadgedBox(badge = { if (toBuy + (state?.notes?.size ?: 0) > 0) Badge { Text("${toBuy + (state?.notes?.size ?: 0)}") } }) {
                            Icon(Icons.Default.ShoppingCart, null)
                        }
                    },
                    label = { Text("To buy") },
                )
                NavigationBarItem(selected = tab == "week", onClick = { onTab("week") }, icon = { Icon(Icons.Default.DateRange, null) }, label = { Text("Weekly") })
            }
        },
        floatingActionButton = {
            if (tab == "pantry") {
                FloatingActionButton(onClick = onAdd) { Icon(Icons.Default.Add, contentDescription = "Add item") }
            } else if (tab == "recipes") {
                FloatingActionButton(onClick = { onEditRecipe(0L) }) { Icon(Icons.Default.Add, contentDescription = "Add recipe") }
            } else if (tab == "shopping" && tickedNow.isNotEmpty() && state != null) {
                ExtendedFloatingActionButton(
                    onClick = {
                        val items = tickedNow.mapNotNull { state.item(it) }
                        onTicked(emptyList())
                        vm.doneShopping(state, items) { message, undo -> scope.undoSnackbar(snackbar, message, undo) }
                        // Late in the week? Offer to start the new week, so this shop counts in it.
                        val anchorNow = vm.weekAnchorDay.value.takeIf { it > 0 }?.let { LocalDate.ofEpochDay(it) }
                        val weekStartNow = Pantry.weekStart(today, DayOfWeek.of(vm.weekStartDay.value), anchorNow)
                        if (today.toEpochDay() - weekStartNow.toEpochDay() >= 5) {
                            scope.launch {
                                val asked = snackbar.showSnackbar("Start the new week now?", actionLabel = "Start", duration = SnackbarDuration.Long)
                                if (asked == SnackbarResult.ActionPerformed) vm.startNewWeek(today)
                            }
                        }
                    },
                    icon = { Icon(Icons.Default.Check, contentDescription = null) },
                    text = { Text("Done shopping · ${tickedNow.size}") },
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        val s = state ?: return@Scaffold
        val modifier = Modifier.fillMaxSize().padding(padding)
        when (tab) {
            "shopping" -> ShoppingList(vm, s, today, currency, snackbar, tickedNow, { id -> onTicked(if (id in ticked) ticked - id else ticked + id) }, onOpen, onBuy, modifier, onBoughtElse = { openBuy(null) }, onTrip = { tripFree = false; tripOpen = true }, onScan = scan, onFree = { tripFree = true; tripOpen = true })
            "week" -> WeekSummary(vm, s, today, currency, snackbar, onOpen, modifier, onThrow = { heard = ""; logThrow = true; logOpen = true }, onQuickLog = { heard = ""; logThrow = false; logOpen = true })
            "recipes" -> RecipesScreen(vm, s, today, currency, snackbar, onEditRecipe, modifier)
            "inventory" -> {
                val kits by vm.kitValues.collectAsStateWithLifecycle()
                InventoryScreen(s, today, currency, onOpen, modifier, kits)
            }
            else -> PantryList(vm, s, today, snackbar, onOpen, onAdd, onTab, { cooking = true }, onSettings, onAgenda, onPlan, modifier, openAdjust, cookingOn, currency)
        }
    }
}

/* ============================ Pantry ============================ */

@Composable
private fun PantryList(
    vm: PantryViewModel,
    state: PantryState,
    today: LocalDate,
    snackbar: SnackbarHostState,
    onOpen: (Long) -> Unit,
    onAdd: () -> Unit,
    onTab: (String) -> Unit,
    onCook: () -> Unit,
    onSettings: () -> Unit,
    onAgenda: () -> Unit,
    onPlan: () -> Unit = {},
    modifier: Modifier,
    openAdjust: Long = 0L,
    cookingOn: Boolean = false,
    currency: String = "EUR",
) {
    val scope = rememberCoroutineScope()
    val weekStart = rememberWeekStart(vm, today)
    var filter by rememberSaveable { mutableStateOf("") }
    var search by rememberSaveable { mutableStateOf("") }
    var adjusting by rememberSaveable { mutableLongStateOf(openAdjust.coerceAtLeast(0L)) }
    var menuItem by rememberSaveable { mutableLongStateOf(0L) }
    var menuKit by rememberSaveable { mutableStateOf<String?>(null) }
    var openKit by rememberSaveable { mutableStateOf<String?>(if (openAdjust == -2L) "Medicine kit" else null) }
    var addMany by rememberSaveable { mutableStateOf<String?>(if (openAdjust == -3L) "Medicine kit" else null) }
    var aiFix by rememberSaveable { mutableStateOf(openAdjust == -4L) }
    val kitNames = state.items.map { it.groupName }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
    val kitValues by vm.kitValues.collectAsStateWithLifecycle()
    state.item(menuItem)?.let { m ->
        TileMenu(m.name, listOf(m), kitNames, false, vm, onChangeAmount = { adjusting = m.id }) { menuItem = 0L }
    }
    menuKit?.let { k ->
        TileMenu(k, state.items.filter { it.groupName.equals(k, ignoreCase = true) }, kitNames, true, vm, null) { menuKit = null }
    }
    openKit?.let { k ->
        KitDialog(vm, state, k, currency, today, kitValues[k], snackbar, onOpen = { openKit = null; onOpen(it) }, onAddMore = { addMany = k }) { openKit = null }
    }
    addMany?.let { k ->
        AddManyDialog(vm, kitNames, snackbar, startKit = k) { addMany = null }
    }
    if (aiFix) AiFixDialog(vm, state, kitNames, snackbar, scope) { aiFix = false }
    var showNew by remember { mutableStateOf(vm.shouldShowWhatsNew()) }
    if (showNew) {
        AlertDialog(
            onDismissRequest = { showNew = false; vm.markWhatsNewSeen() },
            title = { Text("What's new") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("🤖  Fix with AI: ⋮ › Fix with AI. Copy your pantry into Claude or ChatGPT, paste back the changes it writes, check them, Apply. Nothing leaves your phone on its own.")
                    Text("📊  Inventory totals by type now put your own categories in the right place (Health And Fitness counts as Medical).")
                    Text("💊  Kits: ⋮ › Add many, paste your whole list (one per line) and it becomes one kit tile, like Medicine kit. Give the kit one value for Inventory.")
                    Text("🔀  Your order: hold any tile to move it to the front or the end, or hide it from Pantry (it stays in All items and Inventory).")
                    Text("🏷️  Brands inside an item: name the brand when you buy (Yippee, Maggi). The item page shows each brand's count and price, and asks which one you used.")
                    Text("🔎  To buy: start typing and your saved items show up with their pictures. Tap one to add it, instead of making a new note.")
                    Text("🗑️  Thrown away (expired, went bad) has its own section on Weekly with what it cost you, apart from what you used. Tap + Log there.")
                    Text("📦  Inventory shows one total: the estimated value of everything at home, gifts included. Filter it by Everyday or Long-lasting.")
                    Text("🧱  Pantry tiles: each item's picture and what's left. Tap for everything, hold for amount, order and hiding. ⋮ switches between Available, Out of stock and All items.")
                    Text("🧹  Simpler: the mic and ⚡ buttons are gone. Spending is on Weekly only, and this week starts from zero.")
                    Text("🎁  Got things for free? On To buy, tap \"Got things for free? Add them here\". They go into your stock and Inventory, but never count as money spent. Their worth is optional.")
                    Text("🛒  To buy › Bought…: log anything you bought, even if it wasn't on the list. Search, pick a usual buy, or add a new item by name.")
                    Text("🧾  Shop trip: log a whole receipt in one go and check it against the receipt total.")
                    Text("📷  Scan barcodes: link a product once, then scanning opens it. Works offline.")
                    Text("🏷️  On sale: deal prices don't change the usual price. Ticking To buy shows what's left of your weekly budget.")
                }
            },
            confirmButton = { TextButton(onClick = { showNew = false; vm.markWhatsNewSeen() }) { Text("Got it") } },
        )
    }
    val backupTick by vm.backupTick.collectAsStateWithLifecycle()
    val backupDue = remember(backupTick, today, state.items.size) { vm.backupDue(today, state.items.size) }
    state.item(adjusting)?.let { target ->
        AdjustDialog(target, state.stock(target.id), onDismiss = { adjusting = 0L }) { action, amount ->
            adjusting = 0L
            vm.adjust(state, target, action, amount) { message, undo -> scope.undoSnackbar(snackbar, "$message of ${target.name}", undo) }
        }
    }
    if (state.items.isEmpty()) {
        Column(modifier.padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Nothing here yet", style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.height(8.dp))
            Text(
                "Add the things you keep at home: rice, bread, atta, onions, shampoo. Then tap + when you buy more and − when you use some.",
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(20.dp))
            FilledTonalButton(onClick = onAdd) { Text("Add your first item") }
        }
        return
    }

    val categories = orderedCategories(state.usedCategories)
    val active = categories.firstOrNull { it.equals(filter, ignoreCase = true) }
    val query = search.trim()
    val matching = state.items.filter {
        query.isEmpty() || it.name.contains(query, ignoreCase = true) || it.notes.contains(query, ignoreCase = true)
    }
    fun daysToExpiry(item: Item): Long? = Expiry.of(state.entries(item.id), state.stock(item.id), item.expiryDay)?.let { it.toEpochDay() - today.toEpochDay() }
    fun isLow(item: Item): Boolean = state.stock(item.id) > 0 && !(item.skipping(today) || weekendTreatRest(item, today)) &&
        Pantry.status(state.entries(item.id), item.counting(), today) != StockStatus.OK
    val filtered = matching.filter { item ->
        when {
            filter == LOW_CHIP -> isLow(item)
            filter == EXPIRING_CHIP -> daysToExpiry(item)?.let { it <= 7 } == true
            filter == LONG_GROUP -> state.isLong(item.id)
            active != null -> item.category.equals(active, ignoreCase = true)
            else -> true
        }
    }
    // What you have: running low first, then what expires soonest, then A to Z.
    // Your own order first (front, usual, end), then running low, what expires soonest, A to Z. Hidden ones only in All items.
    val available = filtered.filter { state.stock(it.id) > 0 && !it.hiddenHome }.sortedWith(
        compareBy<Item>({ if (isLow(it)) 0 else 1 }, { daysToExpiry(it)?.takeIf { d -> d <= 7 } ?: Long.MAX_VALUE }, { it.name.lowercase() }),
    ).sortedBy { it.homeOrder }
    val outOfStock = filtered.filter { state.stock(it.id) <= 0 && !it.hiddenHome }.sortedBy { it.name.lowercase() }.sortedBy { it.homeOrder }
    fun kitItems(name: String) = state.items.filter { it.groupName.equals(name, ignoreCase = true) }
    val showStrips = filter.isEmpty() && query.isEmpty()
    val expiringSoon = state.items.filter { state.stock(it.id) > 0 && daysToExpiry(it)?.let { d -> d <= 7 } == true }.sortedBy { daysToExpiry(it) }
    val rowFor: @Composable (Item) -> Unit = { row ->
        ItemTile(
            item = row,
            left = state.stock(row.id),
            status = if (isLow(row)) Pantry.status(state.entries(row.id), row.counting(), today) else StockStatus.OK,
            expiringSoon = daysToExpiry(row)?.let { it <= 3 } == true,
            onClick = { onOpen(row.id) },
            onLongClick = { menuItem = row.id },
        )
    }
    val tilesFor: androidx.compose.foundation.lazy.grid.LazyGridScope.(List<Item>, String) -> Unit = { list, prefix ->
        foldKits(list).forEach { t ->
            when (t) {
                is Item -> item(key = "$prefix-${t.id}") { rowFor(t) }
                is KitRef -> item(key = "$prefix-kit-${t.name}") {
                    val inKit = kitItems(t.name)
                    KitTile(t.name, inKit, inKit.count { state.stock(it.id) > 0 }, onClick = { openKit = t.name }, onLongClick = { menuKit = t.name })
                }
            }
        }
    }
    val pager = rememberPagerState { 3 }
    val outList = outOfStock.filter { !it.noRebuy }
    // Everything together: all kinds of items, by type. Things you don't need to buy again come last.
    val everything = when {
        filter == LOW_CHIP || filter == EXPIRING_CHIP || filter == LONG_GROUP || active != null -> filtered
        else -> matching
    }
    val everythingByType = everything.filter { !it.noRebuy }.groupBy { it.category }
    val typeOrder = orderedCategories(everythingByType.keys.toList())
    val notNeeded = everything.filter { it.noRebuy }.sortedBy { it.name.lowercase() }

    Column(modifier) {
        Column(Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it.take(40) },
                placeholder = { Text("Search your pantry") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (search.isNotEmpty()) IconButton(onClick = { search = "" }) { Icon(Icons.Default.Clear, contentDescription = "Clear search") }
                        PantryViewMenu(listOf("Available", "Out of stock", "All items"), listOf(available.size, outList.size, everything.size), pager.currentPage, onAddMany = { addMany = kitNames.firstOrNull() ?: "Medicine kit" }, onAiFix = { aiFix = true }) { scope.launch { pager.animateScrollToPage(it) } }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            val pageNames = listOf("Available", "Out of stock", "All items")
            val pageCounts = listOf(available.size, outList.size, everything.size)
            PantryViewTitle(pageNames[pager.currentPage], pageCounts[pager.currentPage], pager.currentPage, 3)
        }
        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { page ->
            LazyVerticalGrid(
                columns = GridCells.Adaptive(104.dp),
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                when (page) {
                    0 -> {
                        if (backupDue) {
                            item(key = "backup", span = { GridItemSpan(maxLineSpan) }) {
                                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("💾  Back up your pantry", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                        Text("It's been a month. Your data lives only on this phone. Settings → Backup saves a copy you can keep.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onTertiaryContainer)
                                        Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                            TextButton(onClick = { vm.snoozeBackup(today) }) { Text("Later") }
                                            TextButton(onClick = { onSettings() }) { Text("Open Settings") }
                                        }
                                    }
                                }
                            }
                        }
                        if (cookingOn) {
                            item(key = "cook", span = { GridItemSpan(maxLineSpan) }) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(onClick = onCook, modifier = Modifier.weight(1f)) { Text("🍳  Cook a meal") }
                                    OutlinedButton(onClick = onAgenda, modifier = Modifier.weight(1f)) { Text("📅  Week agenda") }
                                }
                            }
                        }
                        if (showStrips && expiringSoon.isNotEmpty()) {
                            item(key = "coming-up", span = { GridItemSpan(maxLineSpan) }) {
                                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text("⏳  Use first", style = MaterialTheme.typography.titleSmall)
                                        expiringSoon.take(5).forEach { it0 ->
                                            val left = daysToExpiry(it0) ?: 0L
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(it0.name, style = MaterialTheme.typography.bodyMedium)
                                                    Text(
                                                        if (left < 0) "Past its best-before date (${Expiry.label(left)})" else "Best before ${Expiry.label(left)}",
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = if (left < 0) statusColor(StockStatus.LAST) else if (left <= 3) statusColor(StockStatus.LOW) else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    )
                                                }
                                                if (left < 0) {
                                                    TextButton(onClick = {
                                                        vm.throwAway(it0.id, state.stock(it0.id), "Expired") { eventId ->
                                                            scope.undoSnackbar(snackbar, "Threw away ${it0.name}") { vm.undo(eventId) }
                                                        }
                                                    }) { Text("Threw away") }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (available.isEmpty()) {
                            item(key = "no-available", span = { GridItemSpan(maxLineSpan) }) { EmptyPage(if (query.isNotEmpty()) "Nothing matches \"$query\"" else "Nothing available right now") }
                        }
                        tilesFor(available, "a")
                    }
                    1 -> {
                        if (outList.isEmpty()) item(key = "no-out", span = { GridItemSpan(maxLineSpan) }) { EmptyPage(if (query.isNotEmpty()) "Nothing matches \"$query\"" else "Nothing is out of stock") }
                        tilesFor(outList, "o")
                    }
                    else -> {
                        if (everything.isEmpty()) item(key = "no-all", span = { GridItemSpan(maxLineSpan) }) { EmptyPage(if (query.isNotEmpty()) "Nothing matches \"$query\"" else "Nothing here") }
                        typeOrder.forEach { type ->
                            val rows = everythingByType[type].orEmpty().sortedBy { it.name.lowercase() }
                            if (rows.isNotEmpty()) {
                                item(key = "t-$type", span = { GridItemSpan(maxLineSpan) }) { SectionTitle("${Categories.emojiFor(type)}  $type · ${rows.size}") }
                                rows.forEach { row -> item(key = "all-${row.id}") { rowFor(row) } }
                            }
                        }
                        if (notNeeded.isNotEmpty()) {
                            item(key = "t-not-needed", span = { GridItemSpan(maxLineSpan) }) { SectionTitle("🚫  Not needed again · ${notNeeded.size}") }
                            notNeeded.forEach { row -> item(key = "nn-${row.id}") { rowFor(row) } }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyPage(text: String) {
    Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp))
}

@Composable
private fun ItemRow(item: Item, state: PantryState, today: LocalDate, onClick: () -> Unit, onUse: () -> Unit, onShare: () -> Unit, onBuy: () -> Unit, onAdjust: () -> Unit) {
    val entries = state.entries(item.id)
    val stock = Pantry.stock(entries)
    val skip = item.skipping(today) || weekendTreatRest(item, today)
    // Skipping it for now: no red or amber warning, just a quiet tag.
    val status = if (skip) StockStatus.OK else Pantry.status(entries, item.counting(), today)
    val alert = stock > 0 && status != StockStatus.OK
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Row(Modifier.padding(start = 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            ItemImage(item.name, item.photoFile, size = 52.dp, category = item.category)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                val expiryLeft = Expiry.of(entries, stock, item.expiryDay)?.let { it.toEpochDay() - today.toEpochDay() }
                                StockPill(stockLabel(item, stock) + (if (skip && Pantry.status(entries, item.counting(), today) != StockStatus.OK) " · skipping" else if (item.refillNeeded && status == StockStatus.OK) " · refill" else "") + "  ±", status, onClick = onAdjust)
                if (stock > 0 && expiryLeft != null && expiryLeft <= 14) {
                    Text(
                        "⏳ Best before " + Expiry.label(expiryLeft),
                        style = MaterialTheme.typography.bodySmall,
                        color = if (expiryLeft < 0) statusColor(StockStatus.LAST) else if (expiryLeft <= 3) statusColor(StockStatus.LOW) else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = if (expiryLeft <= 3) FontWeight.Medium else null,
                    )
                }
                Text(
                    detailLine(item, state, today),
                    style = MaterialTheme.typography.bodySmall,
                    color = if (alert) statusColor(status) else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (alert) FontWeight.Medium else null,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            OutlinedIconButton(onClick = onShare, enabled = stock > 0, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Person, contentDescription = "Shared with friends", modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(4.dp))
            FilledTonalIconButton(onClick = onUse, enabled = stock > 0, modifier = Modifier.size(40.dp)) {
                Text("−", style = MaterialTheme.typography.titleLarge)
            }
            Spacer(Modifier.width(4.dp))
            FilledIconButton(onClick = onBuy, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Add, contentDescription = "Bought more")
            }
        }
    }
}

/* ============================ Shopping list ============================ */

@Composable
private fun ShoppingList(
    vm: PantryViewModel,
    state: PantryState,
    today: LocalDate,
    currency: String,
    snackbar: SnackbarHostState,
    ticked: List<Long>,
    onTick: (Long) -> Unit,
    onOpen: (Long) -> Unit,
    onBuy: (Long) -> Unit,
    modifier: Modifier,
    onBoughtElse: () -> Unit = {},
    onTrip: () -> Unit = {},
    onScan: () -> Unit = {},
    onFree: () -> Unit = {},
) {
    val scope = rememberCoroutineScope()
    var newText by rememberSaveable { mutableStateOf("") }
    val weekFirst by vm.weekStartDay.collectAsStateWithLifecycle()
    val weekAnchor by vm.weekAnchorDay.collectAsStateWithLifecycle()
    val reviewedWeek by vm.weekReviewDay.collectAsStateWithLifecycle()
    val thisWeekStart = Pantry.weekStart(today, DayOfWeek.of(weekFirst), weekAnchor.takeIf { it > 0 }?.let { LocalDate.ofEpochDay(it) })
    // Skipping something "this week" lasts until the next week starts.
    val nextWeekDay = thisWeekStart.plusWeeks(1).toEpochDay()
    var reviewing by rememberSaveable { mutableStateOf(false) }
    var confirmSkipAll by rememberSaveable { mutableStateOf(false) }
    val planned = plannedNeeds(state)
    val plannedIds = planned.map { it.item.id }.toSet()
    val list = state.items.filter { onShoppingList(it, state, today) && it.id !in plannedIds }
    fun status(item: Item) = Pantry.status(state.entries(item.id), item.counting(), today)
    val shopOf = { item: Item -> Pantry.lastShop(state.entries(item.id)) }
    // Usually grouped by where you buy each thing. Once some things are ASAP or Anytime, grouped by that instead.
    val byPriority = list.groupBy { it.buyPriority }
    val sortInside = compareBy<Item>({ shopOf(it).ifEmpty { "~" }.lowercase() }, { status(it).ordinal }, { it.name.lowercase() })
    val priorityTitles = listOf(0 to "⚡  ASAP", 1 to "📌  Priority", 2 to "🕐  Anytime")
    val byShop = list.groupBy { shopOf(it) }
    val sections = shopOrder(byShop.keys).map { shop ->
        shop to byShop[shop].orEmpty().sortedWith(compareBy<Item> { status(it).ordinal }.thenBy { it.name.lowercase() })
    }
    val estimate = (list + planned.map { it.item }).sumOf { Pantry.expectedPriceMinor(it.unitValue(), state.entries(it.id), it.packSize) ?: 0L }
    val hidden = state.items.filter { it.hiddenFromList && status(it) != StockStatus.OK }
    val skipped = state.items.filter { skippedFromList(it, state, today) && it.id !in plannedIds }.sortedBy { it.name.lowercase() }
    val leftToSkip = list.filter { it.id !in ticked }
    val needsReview = list.isNotEmpty() && reviewedWeek != thisWeekStart.toEpochDay()
    fun skipUndo(message: String, undo: () -> Unit) = scope.undoSnackbar(snackbar, message, undo)

    fun add() {
        val text = newText.trim()
        if (text.isEmpty()) return
        vm.addNote(text, state) { matched ->
            if (matched) scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar("$text is in your pantry, so it's marked as needing a refill") }
        }
        newText = ""
    }

    if (confirmSkipAll) {
        AlertDialog(
            onDismissRequest = { confirmSkipAll = false },
            title = { Text("Skip all that's left?") },
            text = { Text("${leftToSkip.size} items you haven't ticked wait in the Skipping section until next week. Add any back whenever you like.") },
            confirmButton = {
                TextButton(onClick = {
                    confirmSkipAll = false
                    vm.markWeekReviewed(thisWeekStart.toEpochDay())
                    vm.skipItems(leftToSkip, nextWeekDay) { undo -> skipUndo("Skipping ${leftToSkip.size} items this week", undo) }
                }) { Text("Skip them") }
            },
            dismissButton = { TextButton(onClick = { confirmSkipAll = false }) { Text("Cancel") } },
        )
    }
    if (reviewing) {
        val toSkip = remember { mutableStateListOf<Long>() }
        AlertDialog(
            onDismissRequest = { reviewing = false },
            title = { Text("Still want these?") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Hint("Switch on the ones you don't feel like buying this week.")
                    LazyColumn(Modifier.heightIn(max = 380.dp)) {
                        list.sortedBy { it.name.lowercase() }.forEach { row ->
                            item(key = row.id) {
                                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(row.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("Skip", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(8.dp))
                                    Switch(checked = row.id in toSkip, onCheckedChange = { on -> if (on) toSkip.add(row.id) else toSkip.remove(row.id) })
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    reviewing = false
                    vm.markWeekReviewed(thisWeekStart.toEpochDay())
                    val chosen = list.filter { it.id in toSkip }
                    if (chosen.isNotEmpty()) vm.skipItems(chosen, nextWeekDay) { undo -> skipUndo("Skipping ${chosen.size} items this week", undo) }
                }) { Text("Done") }
            },
            dismissButton = { TextButton(onClick = { reviewing = false }) { Text("Cancel") } },
        )
    }
    val pager = rememberPagerState { 3 }
    val weekEnd = thisWeekStart.plusDays(6)
    val boughtEvents = state.events
        .filter { it.type == "BOUGHT" && it.toEntry().weekDate.let { d -> !d.isBefore(thisWeekStart) && !d.isAfter(weekEnd) } }
        .sortedByDescending { it.createdAt }
    val boughtTotal = boughtEvents.filter { e -> state.item(e.itemId)?.let { !state.isLong(it.id) && !state.isStock(it.id) } == true }.sumOf { it.priceMinor ?: 0L }
    var editingBought by rememberSaveable { mutableLongStateOf(0L) }
    boughtEvents.firstOrNull { it.id == editingBought }?.let { event ->
        val thing = state.item(event.itemId)
        if (thing != null) {
            EditEventDialog(
                event, thing, currency,
                onDismiss = { editingBought = 0L },
                onSave = { quantity, price -> editingBought = 0L; vm.editEvent(event, quantity, price) { undo -> scope.undoSnackbar(snackbar, "Updated ${thing.name}", undo) } },
                onDelete = { editingBought = 0L; vm.removeEvent(event) { undo -> scope.undoSnackbar(snackbar, "Deleted ${thing.name} purchase", undo) } },
            )
        }
    }
    Column(modifier) {
        PagerTabs(
            listOf("To buy", "Bought this week", "Skipped"),
            listOf(list.size + planned.size + state.notes.size, boughtEvents.size, skipped.size),
            pager,
            Modifier.padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp),
        )
        HorizontalPager(state = pager, modifier = Modifier.weight(1f).fillMaxWidth(), verticalAlignment = Alignment.Top) { page ->
            when (page) {
                0 -> LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "add") {
            OutlinedTextField(
                value = newText,
                onValueChange = { newText = it.take(80) },
                placeholder = { Text("Add something to buy") },
                singleLine = true,
                shape = RoundedCornerShape(24.dp),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { add() }),
                trailingIcon = { IconButton(onClick = { add() }, enabled = newText.isNotBlank()) { Icon(Icons.Default.Add, contentDescription = "Add") } },
                modifier = Modifier.fillMaxWidth(),
            )
            // Your saved items first, with their pictures, so typing "mil" adds your Milk and not a new note.
            val typed = newText.trim()
            if (typed.isNotEmpty()) {
                val matches = state.items.filter { it.name.contains(typed, ignoreCase = true) }
                    .sortedWith(compareBy({ !it.name.startsWith(typed, ignoreCase = true) }, { it.name.lowercase() })).take(5)
                Card(Modifier.fillMaxWidth().padding(top = 6.dp), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                    Column(Modifier.padding(vertical = 4.dp)) {
                        matches.forEach { m ->
                            val onList = m.id in list.map { it.id }
                            Row(
                                Modifier.fillMaxWidth().clickable(enabled = !onList) {
                                    vm.addNote(m.name, state)
                                    newText = ""
                                    scope.launch { snackbar.currentSnackbarData?.dismiss(); snackbar.showSnackbar("${m.name} added to To buy") }
                                }.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                ItemImage(m.name, m.photoFile, size = 36.dp, category = m.category)
                                Spacer(Modifier.width(12.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(m.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(m.unitValue().leftLabel(state.stock(m.id)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(if (onList) "On the list" else "+ Add", style = MaterialTheme.typography.labelLarge, color = if (onList) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary)
                            }
                        }
                        if (matches.none { it.name.equals(typed, ignoreCase = true) }) {
                            Row(Modifier.fillMaxWidth().clickable { add() }.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("📝", modifier = Modifier.width(48.dp), textAlign = TextAlign.Center)
                                Text("Add $typed as a note", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            BuyShortcuts(onBought = onBoughtElse, onTrip = onTrip, onScan = onScan, onFree = onFree)
        }
        if (ticked.isNotEmpty()) {
            item(key = "ticked-budget") {
                val tickedItems = (list + planned.map { it.item }).filter { it.id in ticked }
                val tickedMinor = tickedItems.sumOf { Pantry.expectedPriceMinor(it.unitValue(), state.entries(it.id), it.packSize) ?: 0L }
                val budgetSet by vm.weeklyBudgetMinor.collectAsStateWithLifecycle()
                val budgetsOn by vm.budgetsOn.collectAsStateWithLifecycle()
                val check = com.rachitratnammudaliar.kitchtally.domain.BudgetCheck.after(if (budgetsOn) budgetSet else 0L, weekNumbers(state, thisWeekStart).spentMinor, tickedMinor)
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                    Text(
                        "🧮 Ticked ${tickedItems.size}: about ${Money.format(check.tickedMinor, currency)}" + when {
                            check.leftMinor == null -> ""
                            check.leftMinor >= 0 -> " · ${Money.format(check.leftMinor, currency)} left this week after this"
                            else -> " · ${Money.format(-check.leftMinor, currency)} over this week's budget"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                    )
                }
            }
        }
        if (list.isEmpty() && planned.isEmpty() && state.notes.isEmpty()) {
            item(key = "empty") {
                Column(Modifier.fillMaxWidth().padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🛒", style = MaterialTheme.typography.displaySmall)
                    Spacer(Modifier.height(8.dp))
                    Text("Nothing to buy", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Pantry items appear here when they run out, run low, or you mark them as needing a refill. You can also type anything above.",
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            item(key = "summary") {
                val count = list.size + planned.size + state.notes.size
                if (needsReview) {
                    Card(Modifier.fillMaxWidth().padding(bottom = 8.dp), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("🗓️  New week: still want these ${list.size}?", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            Text("Skip what you don't feel like buying this week. They wait in their own section.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                                TextButton(onClick = { vm.markWeekReviewed(thisWeekStart.toEpochDay()) }) { Text("Keep all") }
                                TextButton(onClick = { reviewing = true }) { Text("Review") }
                            }
                        }
                    }
                }
                Text(
                    "$count to buy" + (if (estimate > 0) " · about ${Money.format(estimate, currency)} at last prices" else "") +
                        if (list.isNotEmpty() || planned.isNotEmpty()) ". Tick what you bought, then tap Done shopping." else "",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(start = 4.dp),
                )
                if (leftToSkip.size > 1) {
                    TextButton(onClick = { confirmSkipAll = true }) { Text("Not this week: skip all that's left (${leftToSkip.size})") }
                }
            }
        }
        if (state.notes.isNotEmpty()) {
            item(key = "notes-title") { SectionTitle("📝  Also need") }
            state.notes.forEach { note ->
                item(key = "note-${note.id}") {
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                        Row(Modifier.padding(start = 4.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(checked = false, onCheckedChange = {
                                vm.deleteNote(note)
                                scope.undoSnackbar(snackbar, "Got ${note.text}") { vm.restoreNote(note) }
                            })
                            Text(note.text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
        if (planned.isNotEmpty()) {
            item(key = "planned-title") { SectionTitle("🍳  For planned meals · ${planned.size}") }
            planned.forEach { need ->
                item(key = "planned-${need.item.id}") {
                    val reason = "for " + need.recipes.joinToString(", ") { r -> r.name + if (r.plannedDay > 0) " · " + Recipes.planLabel(r.plannedDay, today) else "" } +
                        if (need.needed) "" else " (optional)"
                    BuyCard(vm, state, need.item, currency, ticked, onTick, onOpen, onBuy, snackbar, reason, "", nextWeekDay)
                }
            }
        }
        if (byPriority.keys.size > 1) {
            priorityTitles.forEach { (priority, title) ->
                val items = byPriority[priority].orEmpty().sortedWith(sortInside)
                if (items.isNotEmpty()) {
                    item(key = "prio-$priority") { SectionTitle("$title · ${items.size}") }
                    items.forEach { row -> item(key = "buy-${row.id}") { BuyCard(vm, state, row, currency, ticked, onTick, onOpen, onBuy, snackbar, null, shopOf(row), nextWeekDay) } }
                }
            }
        } else {
            sections.forEach { (shop, items) ->
                item(key = "shop-$shop") { SectionTitle(if (shop.isEmpty()) "🛒  Anywhere · ${items.size}" else "🏪  $shop · ${items.size}") }
                items.forEach { row -> item(key = "buy-${row.id}") { BuyCard(vm, state, row, currency, ticked, onTick, onOpen, onBuy, snackbar, null, "", nextWeekDay) } }
            }
        }
        if (hidden.isNotEmpty()) {
            item(key = "hidden") {
                Text(
                    "Hidden until bought: " + hidden.joinToString { it.name },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp),
                )
            }
        }
    }
                1 -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    item(key = "bought-total") {
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                            Column(Modifier.padding(16.dp)) {
                                Text("Spent buying this week", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onPrimaryContainer)
                                Text(Money.format(boughtTotal, currency), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                    if (boughtEvents.isEmpty()) item(key = "no-bought") { EmptyPage("Nothing bought yet this week") }
                    boughtEvents.forEach { event ->
                        val thing = state.item(event.itemId) ?: return@forEach
                        item(key = "bought-${event.id}") {
                            val day = LocalDate.ofEpochDay(event.epochDay)
                            val shop = if (event.shop.isNotEmpty()) " · ${event.shop}" else ""
                            WeekRow(
                                thing,
                                "Bought ${thing.unitValue().label(event.quantity)}$shop · " + day.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault()),
                                event.priceMinor?.let { Money.format(it, currency) },
                            ) { editingBought = event.id }
                        }
                    }
                    item(key = "bought-hint") { Hint("Tap a purchase to fix its amount or price, or to delete it.") }
                }
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (skipped.isEmpty()) item(key = "no-skipped") { EmptyPage("Nothing skipped. Skip things you don't feel like buying this week and they wait here.") }
                    skipped.forEach { row ->
                        item(key = "skipped-${row.id}") {
                            val weekend = !row.skipping(today) && weekendTreatRest(row, today)
                            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                                Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ItemImage(row.name, row.photoFile, size = 40.dp, category = row.category)
                                    Spacer(Modifier.width(12.dp))
                                    Column(Modifier.weight(1f)) {
                                        Text(row.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            when {
                                                weekend -> "Weekend treat · comes up on Thursday"
                                                row.skipUntil >= 9_000_000L -> "On a break until you add it back"
                                                else -> "Skipping · back " + LocalDate.ofEpochDay(row.skipUntil).let { it.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault()) + " " + it.dayOfMonth }
                                            },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                    TextButton(onClick = { if (weekend) vm.setRefillNeeded(row, true) else vm.skipItems(listOf(row), 0L) }) { Text("Add back") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/** One thing on the To buy list, with its tick box and buttons. [reason] says why it's there, e.g. a planned meal. */
@Composable
private fun BuyCard(
    vm: PantryViewModel,
    state: PantryState,
    row: Item,
    currency: String,
    ticked: List<Long>,
    onTick: (Long) -> Unit,
    onOpen: (Long) -> Unit,
    onBuy: (Long) -> Unit,
    snackbar: SnackbarHostState,
    reason: String?,
    shop: String = "",
    nextWeekDay: Long = 0L,
) {
    val scope = rememberCoroutineScope()
    fun status(item: Item) = Pantry.status(state.entries(item.id), item.counting(), LocalDate.now())
        val entries = state.entries(row.id)
        val unit = row.unitValue()
        val buyAmount = Pantry.buyAmount(unit, entries, row.packSize)
        val expected = Pantry.expectedPriceMinor(unit, entries, row.packSize)
        val isTicked = row.id in ticked
        Card(onClick = { onOpen(row.id) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
            Column(Modifier.padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = isTicked, onCheckedChange = { onTick(row.id) })
                    ItemImage(row.name, row.photoFile, size = 46.dp, category = row.category)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Text(row.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        StockPill(stockLabel(row, Pantry.stock(entries)), status(row))
                        Text(
                            state.stockGoals[row.id]?.takeIf { it > 0 }?.let { goal -> "Stock up: ${unit.label(goal)}" + (expected?.takeIf { buyAmount > 0 }?.let { " · about ${Money.format(Math.round(it * goal / buyAmount), currency)}" } ?: "") } ?: ("Usually ${unit.label(buyAmount)}" + (expected?.let { " · ${Money.format(it, currency)}" } ?: "")) + (shop.takeIf { it.isNotBlank() }?.let { " · $it" } ?: ""),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        if (reason != null) {
                            Text("🍳  $reason", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    var menu by remember { mutableStateOf(false) }
                    Box {
                        TextButton(onClick = { menu = true }) { Text("More") }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            listOf(0 to "Move to ASAP", 1 to "Move to Priority", 2 to "Move to Anytime").filter { it.first != row.buyPriority }.forEach { (priority, label) ->
                                DropdownMenuItem(text = { Text(label) }, onClick = { menu = false; vm.setBuyPriority(row, priority) })
                            }
                            if (nextWeekDay > 0) {
                                listOf(nextWeekDay to "Not this week", LocalDate.now().plusWeeks(2).toEpochDay() to "Take a break · 2 weeks", LocalDate.now().plusWeeks(4).toEpochDay() to "Take a break · 4 weeks", 9_999_999L to "Take a break · until I add it back").forEach { (until, label) ->
                                    DropdownMenuItem(text = { Text(label) }, onClick = {
                                        menu = false
                                        vm.skipItems(listOf(row), until) { undo -> scope.undoSnackbar(snackbar, "${row.name}: ${label.lowercase()}", undo) }
                                    })
                                }
                            }
                            DropdownMenuItem(
                                text = { Text("Hide until I buy it") },
                                onClick = {
                                    menu = false
                                    if (row.refillNeeded && status(row) == StockStatus.OK) {
                                        vm.setRefillNeeded(row, false)
                                    } else {
                                        vm.setHidden(row, true)
                                        scope.undoSnackbar(snackbar, "${row.name} hidden until you buy it again") { vm.setHidden(row, false) }
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Not sure to buy again") },
                                onClick = {
                                    menu = false
                                    vm.setUnsure(row, true)
                                    scope.undoSnackbar(snackbar, "${row.name} moved to \"Not sure to buy again\"") { vm.setUnsure(row, false) }
                                },
                            )
                        }
                    }
                    TextButton(onClick = { onBuy(row.id) }) { Text("Price & shop") }
                    FilledTonalButton(onClick = {
                        vm.quickBuy(state, row) { buy ->
                            scope.undoSnackbar(snackbar, "Bought ${unit.label(buy.amount)} of ${row.name}") { vm.undoBuy(buy) }
                        }
                    }) { Text("Bought") }
                }
            }
        }

}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 10.dp, start = 4.dp),
    )
}

/* ============================ Weekly summary ============================ */

@Composable
private fun WeekSummary(vm: PantryViewModel, state: PantryState, today: LocalDate, currency: String, snackbar: SnackbarHostState, onOpen: (Long) -> Unit, modifier: Modifier, onThrow: () -> Unit = {}, onQuickLog: () -> Unit = {}) {
    val scope = rememberCoroutineScope()
    var removingThrown by rememberSaveable { mutableLongStateOf(0L) }
    var offset by rememberSaveable { mutableLongStateOf(0L) }
    var editing by rememberSaveable { mutableLongStateOf(0L) }
    var editingLog by rememberSaveable { mutableLongStateOf(0L) }
    var showBought by rememberSaveable { mutableStateOf(false) }
    val monthAnchorDay by vm.monthAnchorDay.collectAsStateWithLifecycle()
    val budget by vm.budgetMinor.collectAsStateWithLifecycle()
    val weekFirst by vm.weekStartDay.collectAsStateWithLifecycle()
    val weekAnchor by vm.weekAnchorDay.collectAsStateWithLifecycle()
    val anchor = weekAnchor.takeIf { it > 0 }?.let { LocalDate.ofEpochDay(it) }
    val start = Pantry.weekStart(today, DayOfWeek.of(weekFirst), anchor).minusWeeks(offset)
    val categoryOf: (Long) -> String = { id -> state.item(id)?.category ?: "Other" }
    val week = Pantry.week(start, state.entriesByItem, isLong = { state.isLong(it) }, isStock = { state.isStock(it) }, categoryOf = categoryOf, freshFrom = state.weekFresh)
    val used = week.items.filter { it.used > 0 }
    val numbers = weekNumbers(state, start)
    val weekLogs = state.quickLogs.filter { LocalDate.ofEpochDay(it.epochDay).let { d -> !d.isBefore(start) && !d.isAfter(start.plusDays(6)) } }
    val clock = java.time.format.DateTimeFormatter.ofPattern("HH:mm")
    val weekBought = state.events
        .filter { it.type == "BOUGHT" && it.toEntry().weekDate.let { d -> !d.isBefore(start) && !d.isAfter(start.plusDays(6)) } }
        .sortedByDescending { it.createdAt }
    val waste = com.rachitratnammudaliar.kitchtally.domain.Waste.between(state.entriesByItem, start, start.plusDays(6))
    val startedText = if (offset == 0L && state.weekCutoffMs > 0) {
        val moment = java.time.Instant.ofEpochMilli(state.weekCutoffMs).atZone(java.time.ZoneId.systemDefault())
        "Counting from " + moment.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault()) + " " + moment.format(clock)
    } else null

    if (showBought) {
        AlertDialog(
            onDismissRequest = { showBought = false },
            title = { Text("Bought this week") },
            text = {
                LazyColumn(Modifier.heightIn(max = 420.dp)) {
                    if (weekBought.isEmpty() && weekLogs.isEmpty()) item { Text("Nothing bought yet this week.") }
                    weekBought.forEach { e ->
                        val thing = state.item(e.itemId) ?: return@forEach
                        item(key = e.id) {
                            Row(
                                Modifier.fillMaxWidth().clickable { showBought = false; editing = e.id }.padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(thing.name, style = MaterialTheme.typography.bodyLarge)
                                    Text(thing.unitValue().label(e.quantity), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(e.priceMinor?.let { Money.format(it, currency) } ?: if (e.free) "🎁 free" else "no price", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                    if (weekLogs.isNotEmpty()) item(key = "logs-title") { Text("Quick logs", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(top = 12.dp)) }
                    weekLogs.forEach { log ->
                        item(key = "log-${log.id}") {
                            Row(Modifier.fillMaxWidth().clickable { showBought = false; editingLog = log.id }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("${com.rachitratnammudaliar.kitchtally.domain.QuickTag.fromName(log.tag).emoji}  ${log.note.ifBlank { com.rachitratnammudaliar.kitchtally.domain.QuickTag.fromName(log.tag).label }}", modifier = Modifier.weight(1f))
                                Text(log.amountMinor?.let { Money.format(it, currency) } ?: "no cost", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { showBought = false }) { Text("Close") } },
        )
    }
    if (removingThrown != 0L) {
        AlertDialog(
            onDismissRequest = { removingThrown = 0L },
            title = { Text("Not thrown away?") },
            text = { Text("Remove this and put it back in your stock.") },
            confirmButton = { TextButton(onClick = { vm.undo(removingThrown); removingThrown = 0L }) { Text("Remove") } },
            dismissButton = { TextButton(onClick = { removingThrown = 0L }) { Text("Keep") } },
        )
    }
    state.quickLogs.firstOrNull { it.id == editingLog }?.let { log ->
        EditQuickLogDialog(
            log, currency,
            onDismiss = { editingLog = 0L },
            onSave = { editingLog = 0L; vm.updateQuickLog(it) },
            onDelete = { editingLog = 0L; vm.deleteQuickLog(log) { undo -> scope.undoSnackbar(snackbar, "Deleted ${log.note.ifBlank { "quick log" }}", long = true, onUndo = undo) } },
        )
    }
    state.events.firstOrNull { it.id == editing }?.let { event ->
        val thing = state.item(event.itemId)
        if (thing != null) {
            EditEventDialog(
                event, thing, currency,
                onDismiss = { editing = 0L },
                onSave = { quantity, price -> editing = 0L; vm.editEvent(event, quantity, price) { undo -> scope.undoSnackbar(snackbar, "Updated ${thing.name}", undo) } },
                onDelete = { editing = 0L; vm.removeEvent(event) { undo -> scope.undoSnackbar(snackbar, "Deleted ${thing.name} use", undo) } },
            )
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "range") {
            Row(verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { offset++ }) { Text("‹ Earlier") }
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${start.format(shortDate)} – ${start.plusDays(6).format(shortDate)}", style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                    if (startedText != null) Text(startedText, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TextButton(onClick = { offset-- }, enabled = offset > 0) { Text("Later ›") }
            }
        }
        item(key = "money") {
            WeekNumbersCard(numbers, currency, big = true, onSpent = { showBought = true })
        }
        item(key = "extras-title") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("🍽️ Quick logs", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(if (weekLogs.isEmpty()) "Meals outside or snacks that aren't items" else "${Money.format(numbers.extrasMinor, currency)} this week", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (offset == 0L) TextButton(onClick = onQuickLog) { Text("+ Log") }
            }
        }
        weekLogs.forEach { log -> item(key = "q-${log.id}") { QuickLogRow(log, currency) { editingLog = log.id } } }
        item(key = "review") {
            val top = week.spentByCategory.entries.maxByOrNull { it.value }
            val lines = buildList {
                if (top != null) add("${Categories.emojiFor(top.key)} Most used: ${top.key}, worth ${Money.format(top.value, currency)}")
                if (week.cravingMinor > 0) add("🍫 Cravings: ${Money.format(week.cravingMinor, currency)}")
            }
            if (lines.isNotEmpty()) {
                Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("Your week in short", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium) }
                    }
                }
            }
        }
        item(key = "waste-title") {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                Column(Modifier.weight(1f)) {
                    Text("🗑️ Thrown away", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    if (waste.isNotEmpty()) Text("About ${Money.format(com.rachitratnammudaliar.kitchtally.domain.Waste.totalMinor(waste), currency)} lost this week", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (offset == 0L) TextButton(onClick = onThrow) { Text("+ Log") }
            }
        }
        if (waste.isEmpty()) {
            item(key = "waste-empty") { Hint("Nothing thrown away. Expired or went bad? Tap + Log, or say \"the milk expired\".") }
        }
        waste.forEach { t ->
            val thing = state.item(t.itemId) ?: return@forEach
            item(key = "w-${t.entryId}") {
                Card(onClick = { removingThrown = t.entryId }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f))) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                        ItemImage(thing.name, thing.photoFile, size = 36.dp, category = thing.category)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(thing.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                            Text(
                                listOf(thing.unitValue().label(t.quantity), t.reason, t.date.dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault())).filter { it.isNotBlank() }.joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Text(t.valueMinor?.let { Money.format(it, currency) } ?: "", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
        if (week.items.isEmpty() && week.longItems.isEmpty() && weekLogs.isEmpty()) {
            item(key = "empty") {
                Text(
                    "Nothing used or bought this week. Tap − or 🍳 Cook a meal when you use something, and it shows up here.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 16.dp).fillMaxWidth(),
                    textAlign = TextAlign.Center,
                )
            }
        }
        if (used.isNotEmpty()) {
            item(key = "used-title") { SectionLabel("Used this week") }
            used.forEach { w ->
                val thing = state.item(w.itemId) ?: return@forEach
                val unit = thing.unitValue()
                item(key = "u-${w.itemId}") {
                    WeekRow(thing, "Used ${unit.label(w.used)}" + if (w.shared > 0) " (${unit.label(w.shared)} shared)" else "", if (w.spentMinor > 0) Money.format(w.spentMinor, currency) else null) { onOpen(thing.id) }
                }
            }
        }
        if (week.longItems.isNotEmpty()) {
            item(key = "long-title") { SectionLabel("Long-lasting things") }
            week.longItems.forEach { w ->
                val thing = state.item(w.itemId) ?: return@forEach
                val text = if (w.bought > 0) "Bought ${thing.unitValue().label(w.bought)}" else "In use"
                item(key = "l-${w.itemId}") {
                    WeekRow(thing, text, if (w.spentMinor > 0) Money.format(w.spentMinor, currency) else null) { onOpen(thing.id) }
                }
            }
            item(key = "long-hint") {
                val monthLong = Pantry.month(today.withDayOfMonth(1), state.entriesByItem, isLong = { state.isLong(it) }, categoryOf = categoryOf).longMinor
                Hint(
                    "Face cream, perfume, dishwashing liquid and other things that last a month or more are kept out of the lists above." +
                        if (monthLong > 0) " Spent on them this month: ${Money.format(monthLong, currency)}." else "",
                )
            }
        }
        item(key = "spent") {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    val weeklyBudgetSet by vm.weeklyBudgetMinor.collectAsStateWithLifecycle()
                    val budgetsOn by vm.budgetsOn.collectAsStateWithLifecycle()
                    val weeklyBudget = if (budgetsOn) weeklyBudgetSet else 0L
                    if (weeklyBudget > 0) {
                        val spentWeek = numbers.spentMinor
                        Text("This week: ${Money.format(spentWeek, currency)} of ${Money.format(weeklyBudget, currency)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        LinearProgressIndicator(progress = { (spentWeek.toFloat() / weeklyBudget).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), gapSize = 0.dp, drawStopIndicator = {})
                        Hint(if (spentWeek <= weeklyBudget) "${Money.format(weeklyBudget - spentWeek, currency)} left this week" else "${Money.format(spentWeek - weeklyBudget, currency)} over this week")
                    }
                    if (budget > 0) {
                        if (weeklyBudget > 0) HorizontalDivider()
                        val monthStart = Pantry.monthStart(today, monthAnchorDay.takeIf { it > 0 }?.let { LocalDate.ofEpochDay(it) })
                        val month = Pantry.spentBetween(state.entriesByItem.filterKeys { !state.isLong(it) }, monthStart, today) +
                            com.rachitratnammudaliar.kitchtally.domain.Extras.totalMinor(com.rachitratnammudaliar.kitchtally.domain.Extras.between(state.extras, monthStart, today))
                        Text("This month: ${Money.format(month, currency)} of ${Money.format(budget, currency)}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        LinearProgressIndicator(progress = { (month.toFloat() / budget).coerceIn(0f, 1f) }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), gapSize = 0.dp, drawStopIndicator = {})
                        Hint(if (month <= budget) "${Money.format(budget - month, currency)} left this month" else "${Money.format(month - budget, currency)} over this month")
                    }
                    if (week.spentByCategory.isNotEmpty()) {
                        if (weeklyBudget > 0 || budget > 0) HorizontalDivider()
                        SectionLabel("Used this week, by type")
                        val max = week.spentByCategory.values.maxOrNull() ?: 1L
                        week.spentByCategory.entries.sortedByDescending { it.value }.forEach { (category, minor) ->
                            Column {
                                Row {
                                    Text("${Categories.emojiFor(category)}  $category", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                                    Text(Money.format(minor, currency), style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                                }
                                Spacer(Modifier.height(4.dp))
                                LinearProgressIndicator(progress = { minor.toFloat() / max }, modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)), gapSize = 0.dp, drawStopIndicator = {})
                            }
                        }
                    } else if (weeklyBudget == 0L && budget == 0L) {
                        Hint("Set a weekly or monthly budget in Settings to see how you are doing.")
                    }
                }
            }
        }
    }
}

@Composable
internal fun WeekRow(item: Item, text: String, money: String?, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            ItemImage(item.name, item.photoFile, size = 42.dp, category = item.category)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (money != null) Text(money, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}
