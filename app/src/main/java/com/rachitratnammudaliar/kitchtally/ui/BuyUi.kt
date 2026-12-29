package com.rachitratnammudaliar.kitchtally.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.rachitratnammudaliar.kitchtally.data.Item
import com.rachitratnammudaliar.kitchtally.data.unitValue
import com.rachitratnammudaliar.kitchtally.domain.Barcodes
import com.rachitratnammudaliar.kitchtally.domain.Categories
import com.rachitratnammudaliar.kitchtally.domain.Money
import com.rachitratnammudaliar.kitchtally.domain.Pantry
import com.rachitratnammudaliar.kitchtally.domain.Qty
import com.rachitratnammudaliar.kitchtally.domain.Shops
import com.rachitratnammudaliar.kitchtally.domain.Trip
import com.rachitratnammudaliar.kitchtally.domain.TripLine
import com.rachitratnammudaliar.kitchtally.domain.UsualBuys
import kotlinx.coroutines.launch
import java.time.LocalDate

/* ============================ Barcode scanning ============================ */

/** What a scan found, ready for the purchase box. */
sealed class Scanned {
    data class Known(val itemId: Long) : Scanned()
    data class New(val code: String) : Scanned()
}

/**
 * Opens the camera scanner (offline). Linked codes come back as the item; new codes as a code to link.
 * Weighing labels and non-product codes get a short explanation instead.
 */
@Composable
fun rememberBarcodeScan(state: PantryState?, snackbar: SnackbarHostState, onScanned: (Scanned) -> Unit): () -> Unit {
    val scope = rememberCoroutineScope()
    val launcher = rememberLauncherForActivityResult(ScanContract()) { result ->
        val raw = result.contents ?: return@rememberLauncherForActivityResult
        when (val read = Barcodes.read(raw)) {
            is Barcodes.Read.Product -> {
                val item = state?.itemForCode(read.code)
                onScanned(if (item != null) Scanned.Known(item.id) else Scanned.New(read.code))
            }
            Barcodes.Read.Weighed -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar("That's the shop's weighing label. It changes every time, so pick the item instead.", duration = androidx.compose.material3.SnackbarDuration.Long)
            }
            Barcodes.Read.NotProduct -> scope.launch {
                snackbar.currentSnackbarData?.dismiss()
                snackbar.showSnackbar("That isn't a product barcode. Try the one with numbers under it.", duration = androidx.compose.material3.SnackbarDuration.Long)
            }
        }
    }
    return {
        launcher.launch(
            ScanOptions()
                .setDesiredBarcodeFormats(ScanOptions.PRODUCT_CODE_TYPES)
                .setPrompt("Point at the barcode")
                .setBeepEnabled(false)
                .setOrientationLocked(false),
        )
    }
}

/* ============================ One purchase ============================ */

/**
 * Log a purchase of any item, on the To buy list or not. Search, a usual buy, a scan, or a new item by name.
 * [forTrip] adds a line to a shop trip instead of saving straight away.
 * [newCode] is a barcode scanned for the first time: it's linked to the item picked here.
 */
@Composable
fun BuyDialog(
    vm: PantryViewModel,
    state: PantryState,
    currency: String,
    snackbar: SnackbarHostState,
    today: LocalDate,
    presetItemId: Long = 0L,
    newCode: String? = null,
    forTrip: Boolean = false,
    /** Got for free: nothing spent, the price box is what it's worth. On a free trip it's always on. */
    freeMode: Boolean = false,
    onScan: (() -> Unit)? = null,
    onTripLine: (TripLine) -> Unit = {},
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    var itemId by rememberSaveable { mutableStateOf(presetItemId) }
    var search by rememberSaveable { mutableStateOf("") }
    var amount by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var shop by rememberSaveable { mutableStateOf<String?>(null) }
    var onSale by rememberSaveable { mutableStateOf(false) }
    var creating by rememberSaveable { mutableStateOf("") }
    var free by rememberSaveable { mutableStateOf(freeMode) }
    var brand by rememberSaveable { mutableStateOf("") }
    LaunchedEffect(presetItemId) { if (presetItemId != 0L) itemId = presetItemId }
    val item = state.item(itemId)
    val entries = item?.let { state.entries(it.id) }.orEmpty()
    val unit = item?.unitValue()
    val usualAmount = item?.let { Pantry.buyAmount(it.unitValue(), entries, it.packSize) }
    val amountValue = amount.takeIf { it.isNotBlank() }?.let { Qty.parse(it) }?.let { if (unit?.isLevel == true) it / 100 else it }
    val amountBad = amount.isNotBlank() && (amountValue == null || amountValue <= 0)
    val q = amountValue ?: usualAmount ?: 1.0
    val priceMinor = price.takeIf { it.isNotBlank() }?.let { Money.parseToMinor(it) }
    val priceBad = price.isNotBlank() && priceMinor == null
    val usualPrice = item?.let { Pantry.priceFor(entries, q) }
    val lastShop = Pantry.lastShop(entries)
    val shopNow = shop ?: vm.preferredShop.ifBlank { lastShop }
    val shopOptions = Shops.options(state.events.map { it.shop }.filter { it.isNotBlank() }.distinct())

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (newCode != null && item == null) "New barcode: which item is it?" else if (forTrip) "Add to the trip" else if (free) "Got something for free" else "Bought something") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // The dialog has its own window: put its keyboard away when a box is ticked, so Log purchase shows.
                val kb = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
                if (newCode != null && item == null) Hint("Pick it once and next time scanning this code opens it straight away.")
                if (item == null) {
                    if (creating.isNotEmpty()) {
                        Text("Adding $creating…", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = search, onValueChange = { search = it.take(40) }, label = { Text("Search your items") },
                                singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f),
                            )
                            if (onScan != null && newCode == null) {
                                IconButton(onClick = onScan) { Text("📷", modifier = Modifier.semantics { contentDescription = "Scan barcode" }) }
                            }
                        }
                        val term = search.trim()
                        if (term.isEmpty()) {
                            val usual = UsualBuys.ids(state.entriesByItem, today).mapNotNull { state.item(it) }
                            if (usual.isNotEmpty()) {
                                Text("Usual buys", style = MaterialTheme.typography.labelLarge)
                                ChipRow(usual, null, { "${Categories.emojiFor(it.category)} ${it.name}" }, { itemId = it.id })
                            }
                        } else {
                            val matches = state.items.filter { com.rachitratnammudaliar.kitchtally.domain.Insights.matches(it.name,term) }
                                .sortedWith(compareBy({ !it.name.startsWith(term, ignoreCase = true) }, { it.name.lowercase() })).take(6)
                            // Right under the search box, so the keyboard never hides it.
                            if (matches.none { it.name.equals(term, ignoreCase = true) }) {
                                OutlinedButton(onClick = {
                                    creating = term
                                    vm.createItem(term) { id -> itemId = id; creating = "" }
                                }, modifier = Modifier.fillMaxWidth()) { Text("+ Add $term as a new item", maxLines = 2) }
                            }
                            matches.forEach { m ->
                                Row(Modifier.fillMaxWidth().clickable { itemId = m.id }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${Categories.emojiFor(m.category)}  ${m.name}", modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(m.unitValue().leftLabel(state.stock(m.id)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ItemImage(item.name, item.photoFile, size = 40.dp, category = item.category)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(item.unitValue().leftLabel(state.stock(item.id)) + " now", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        if (newCode == null && presetItemId == 0L) TextButton(onClick = { itemId = 0L; amount = ""; price = ""; brand = ""; onSale = false }) { Text("Change") }
                    }
                    if (newCode != null) Hint("This barcode will open ${item.name} from now on.")
                    val u = item.unitValue()
                    NumberField(
                        amount, { amount = it },
                        if (u.isLevel) "How much, in % (100 = one full)" else "How many ${u.plural}",
                        isError = amountBad, error = "Type a number",
                        placeholder = usualAmount?.let { "usual: ${u.label(it)}" } ?: "",
                    )
                    if (!forTrip) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { kb?.hide(); free = !free }) {
                            Checkbox(checked = free, onCheckedChange = { kb?.hide(); free = it })
                            Column {
                                Text("🎁 Got for free")
                                Text("A gift or left by friends. Nothing spent.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                    if (free) {
                        NumberField(
                            price, { price = it }, "Worth about ($currency, optional)",
                            isError = priceBad, error = "Type a price like 2.89",
                            placeholder = usualPrice?.let { "you paid ${Money.minorToInput(it)} last time" } ?: "leave empty if unsure",
                        )
                        Hint(if (usualPrice != null && price.isBlank()) "Empty: Inventory values it at what you usually pay. It's never counted as spending." else "Only used for what Inventory is worth. Never counted as spending.")
                    } else {
                        NumberField(
                            price, { price = it }, "Price paid in total ($currency)",
                            isError = priceBad, error = "Type a price like 2.89",
                            placeholder = if (forTrip) "Receipt line total" else usualPrice?.let { "Usual total: ${Money.minorToInput(it)}" } ?: "Unknown",
                        )
                        val effective = priceMinor ?: usualPrice?.takeIf { !forTrip && price.isBlank() && !onSale }
                        if (!amountBad && effective != null && q > 0) {
                            val purchase = com.rachitratnammudaliar.kitchtally.domain.Entry(
                                com.rachitratnammudaliar.kitchtally.domain.EventType.BOUGHT, today, q, effective)
                            Pantry.unitPriceMinor(purchase, u)?.let { rate ->
                                val previous = entries.filter { it.type == com.rachitratnammudaliar.kitchtally.domain.EventType.BOUGHT && !it.free && it.priceMinor != null }
                                    .maxWithOrNull(compareBy({ it.date },{ it.createdAt }))?.let { Pantry.unitPriceMinor(it,u) }
                                if (priceMinor != null && previous != null && previous > 0 && rate > previous * 1.25)
                                    Hint("Check price · ${Math.round(100.0 * (rate-previous)/previous)}% above last purchase (${Money.format(previous,currency)} ${u.priceLabel})")
                                Hint((if (priceMinor == null) "Will use usual price · " else "") +
                                    "${u.label(q)} · ${Money.format(rate, currency)} ${u.priceLabel}")
                            }
                        } else if (onSale && price.isBlank()) Hint("Enter the discounted total or leave the price unknown.")
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { kb?.hide(); onSale = !onSale }) {
                            Checkbox(checked = onSale, onCheckedChange = { kb?.hide(); onSale = it })
                            Column {
                                Text("🏷️ On sale")
                                Text("A deal price, not used as the usual price", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        if (!forTrip) {
                            Text("Shop", style = MaterialTheme.typography.labelLarge)
                            ChipRow(shopOptions, shopOptions.firstOrNull { it.equals(shopNow, ignoreCase = true) }, { it }, { shop = if (it.equals(shopNow, ignoreCase = true)) "" else it })
                        }
                    }
                    run {
                        // Brand or type (Maggi, Yippee): each keeps its own count and price on the item page.
                        val brands = com.rachitratnammudaliar.kitchtally.domain.Brands.names(entries)
                        if (brands.isNotEmpty()) ChipRow(brands, brands.firstOrNull { it.equals(brand, ignoreCase = true) }, { it }, { kb?.hide(); brand = if (brand.equals(it, ignoreCase = true)) "" else it })
                        OutlinedTextField(
                            value = brand, onValueChange = { brand = it.take(30) }, label = { Text("Brand or type (optional)") }, placeholder = { Text("e.g. Maggi") }, singleLine = true,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = androidx.compose.ui.text.input.ImeAction.Done),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onDone = { kb?.hide() }),
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = item != null && !amountBad && !priceBad, onClick = {
                val chosen = item ?: return@TextButton
                if (newCode != null) vm.linkBarcode(newCode, chosen.id)
                onDismiss()
                if (forTrip) {
                    onTripLine(TripLine(chosen.id, q, priceMinor, onSale && !free, brand.trim()))
                } else {
                    vm.buy(state, chosen, q, priceMinor, shopNow, onSale, free = free, valueMinor = if (free) priceMinor else null, brand = brand) { m, u -> scope.undoSnackbar(snackbar, m, u) }
                }
            }) { Text(if (forTrip) "Add" else if (free) "Log it" else "Log purchase") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/* ============================ Shop trip ============================ */

private val tripSaver = Saver<List<TripLine>, List<String>>(
    save = { lines -> lines.map { "${it.itemId}|${it.amount}|${it.priceMinor ?: ""}|${it.onSale}|${it.brand}" } },
    restore = { saved ->
        saved.mapNotNull { s ->
            val p = s.split("|", limit = 5)
            val id = p.getOrNull(0)?.toLongOrNull() ?: return@mapNotNull null
            TripLine(id, p.getOrNull(1)?.toDoubleOrNull() ?: return@mapNotNull null, p.getOrNull(2)?.toLongOrNull(), p.getOrNull(3) == "true", p.getOrNull(4).orEmpty())
        }
    },
)

/** A whole shop in one go: pick the shop, add what you bought, check against the receipt, save once. */
@Composable
fun ShopTripDialog(vm: PantryViewModel, state: PantryState, currency: String, snackbar: SnackbarHostState, today: LocalDate, startFree: Boolean = false, onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var lines by rememberSaveable(stateSaver = tripSaver) { mutableStateOf(listOf<TripLine>()) }
    var shop by rememberSaveable { mutableStateOf(vm.preferredShop) }
    var paste by rememberSaveable { mutableStateOf(false) }
    var deposit by rememberSaveable { mutableStateOf(0L) }
    var receipt by rememberSaveable { mutableStateOf("") }
    var adding by rememberSaveable { mutableStateOf(false) }
    var addingItem by rememberSaveable { mutableStateOf(0L) }
    var addingCode by rememberSaveable { mutableStateOf<String?>(null) }
    var confirmLeave by rememberSaveable { mutableStateOf(false) }
    var find by rememberSaveable { mutableStateOf("") }
    var free by rememberSaveable { mutableStateOf(startFree) }
    val scan = rememberBarcodeScan(state, snackbar) { s ->
        when (s) {
            is Scanned.Known -> { addingItem = s.itemId; addingCode = null }
            is Scanned.New -> { addingItem = 0L; addingCode = s.code }
        }
        adding = true
    }
    val shopOptions = Shops.options(state.events.map { it.shop }.filter { it.isNotBlank() }.distinct())
    val total = Trip.totalMinor(lines)
    val receiptMinor = receipt.takeIf { it.isNotBlank() }?.let { Money.parseToMinor(it) }
    fun leave() { if (lines.isEmpty()) onDismiss() else confirmLeave = true }

    if (paste) {
        ReceiptDialog(state,currency,{ paste = false }) { purchases, extra ->
            lines = purchases.fold(lines) { acc, line -> Trip.add(acc,line) }
            deposit += extra
            paste = false
        }
        return
    }
    if (adding) {
        BuyDialog(
            vm, state, currency, snackbar, today,
            presetItemId = addingItem, newCode = addingCode, forTrip = true, freeMode = free, onScan = { adding = false; scan() },
            onTripLine = { lines = Trip.add(lines, it) },
            onDismiss = { adding = false; addingItem = 0L; addingCode = null },
        )
    }
    if (confirmLeave) {
        AlertDialog(
            onDismissRequest = { confirmLeave = false },
            title = { Text("Leave without saving?") },
            text = { Text("The ${lines.size} things you added won't be logged.") },
            confirmButton = { TextButton(onClick = { confirmLeave = false; onDismiss() }) { Text("Leave") } },
            dismissButton = { TextButton(onClick = { confirmLeave = false }) { Text("Keep going") } },
        )
    }
    Dialog(onDismissRequest = { leave() }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
            Column(Modifier.fillMaxSize().systemBarsPadding().imePadding()) {
                Row(Modifier.fillMaxWidth().padding(start = 8.dp, end = 16.dp, top = 24.dp), verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = { leave() }) { Text("Close") }
                    Text(if (free) "🎁 Got for free" else "🧾 Shop trip", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                    Button(enabled = lines.isNotEmpty(), onClick = {
                        vm.logTrip(state, shop, lines, free) { m, u -> scope.undoSnackbar(snackbar, m, u) }
                        onDismiss()
                    }) { Text("Save") }
                }
                // Keep reconciliation visible while the keyboard covers the bottom of the list.
                if (!free && receiptMinor != null) {
                    val diff = Trip.differenceMinor(lines, receiptMinor) - deposit
                    Text(
                        when {
                            lines.any { it.priceMinor == null } -> "Enter missing prices to check the receipt"
                            diff == 0L -> "✅ Matches the receipt"
                            diff > 0L -> "${Money.format(diff, currency)} less than the receipt"
                            else -> "${Money.format(-diff, currency)} more than the receipt"
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (diff == 0L) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.error,
                    )
                }
                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable(enabled = lines.isEmpty()) { free = !free; deposit = 0L }) {
                        Checkbox(checked = free, onCheckedChange = { free = it; deposit = 0L }, enabled = lines.isEmpty())
                        Column {
                            Text("🎁 Got for free")
                            Text(if (lines.isEmpty()) "Gifts or things friends left you. Nothing spent." else "Set before adding things.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (!free) {
                        Text("Where did you shop?", style = MaterialTheme.typography.labelLarge)
                        ChipRow(shopOptions, shopOptions.firstOrNull { it.equals(shop, ignoreCase = true) }, { it }, { shop = if (it.equals(shop, ignoreCase = true)) "" else it })
                    }
                    if (!free) {
                        TextButton(onClick = { paste = true }) { Text("Paste receipt") }
                        if (deposit > 0) TextButton(onClick = { deposit = 0L }) {
                            Text("Deposit ${Money.format(deposit,currency)} · remove")
                        }
                    }
                    // Search your saved items right here; tap one to enter how many and what it cost (or is worth).
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = find, onValueChange = { find = it.take(40) }, label = { Text("Search your items to add") },
                            singleLine = true, shape = RoundedCornerShape(16.dp), modifier = Modifier.weight(1f),
                        )
                        IconButton(onClick = scan) { Text("📷", modifier = Modifier.semantics { contentDescription = "Scan barcode" }) }
                    }
                    val term = find.trim()
                    if (term.isEmpty()) {
                        val usual = UsualBuys.ids(state.entriesByItem, today).mapNotNull { state.item(it) }
                        if (usual.isNotEmpty()) ChipRow(usual, null, { "${Categories.emojiFor(it.category)} ${it.name}" }, { addingItem = it.id; addingCode = null; adding = true })
                    } else {
                        val matches = state.items.filter { com.rachitratnammudaliar.kitchtally.domain.Insights.matches(it.name,term) }
                            .sortedWith(compareBy({ !it.name.startsWith(term, ignoreCase = true) }, { it.name.lowercase() })).take(6)
                        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)) {
                            Column(Modifier.padding(vertical = 4.dp)) {
                                matches.forEach { m ->
                                    Row(
                                        Modifier.fillMaxWidth().clickable { find = ""; addingItem = m.id; addingCode = null; adding = true }.padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        ItemImage(m.name, m.photoFile, size = 36.dp, category = m.category)
                                        Spacer(Modifier.width(12.dp))
                                        Column(Modifier.weight(1f)) {
                                            Text(m.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(m.unitValue().leftLabel(state.stock(m.id)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                        Text("+ Add", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                                if (matches.none { it.name.equals(term, ignoreCase = true) }) {
                                    Row(
                                        Modifier.fillMaxWidth().clickable {
                                            find = ""
                                            vm.createItem(term) { id -> addingItem = id; addingCode = null; adding = true }
                                        }.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("✨", modifier = Modifier.width(48.dp))
                                        Text("Add $term as a new item", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                    if (lines.isEmpty()) Hint(if (free) "Search each thing above, then enter how many and roughly what it's worth (optional)." else "Search each thing from your receipt above, then enter how many and what it cost. Same item twice adds up.")
                    lines.forEach { line ->
                        val it = state.item(line.itemId) ?: return@forEach
                        TripRow(it, line, currency, free) { lines = lines.filterNot { l -> l == line } }
                    }
                    HorizontalDivider()
                    if (!free) NumberField(receipt, { receipt = it }, "Receipt total (optional)", isError = receipt.isNotBlank() && receiptMinor == null, error = "Type a price like 23.40", placeholder = "from the bottom of the receipt")
                    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                "${lines.size} thing${if (lines.size == 1) "" else "s"} · ${if (free) "worth about " else ""}${Money.format(total, currency)}",
                                style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                            )
                            val noPrice = lines.count { it.priceMinor == null }
                            if (noPrice > 0) Text("$noPrice without a ${if (free) "value: Inventory uses what you usually pay" else "price"}", style = MaterialTheme.typography.bodySmall)
                            if (free) Text("Nothing spent. Weekly and your budget stay the same.", style = MaterialTheme.typography.bodySmall)

                        }
                    }
                    Spacer(Modifier.padding(bottom = 24.dp))
                }
            }
        }
    }
}

@Composable
private fun TripRow(item: Item, line: TripLine, currency: String, free: Boolean, onRemove: () -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp)) {
        Row(Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(Categories.emojiFor(item.category))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (line.brand.isNotBlank()) Text(line.brand, style = MaterialTheme.typography.bodySmall)
                Text(item.unitValue().label(line.amount) + if (line.onSale) " · 🏷️ on sale" else "", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(line.priceMinor?.let { (if (free) "≈ " else "") + Money.format(it, currency) } ?: if (free) "🎁" else "no price", fontWeight = FontWeight.Medium)
            TextButton(onClick = onRemove) { Text("✕", modifier = Modifier.semantics { contentDescription = "Remove ${item.name}" }) }
        }
    }
}

/** Kept small so it can sit under the To buy box: Bought something else, Shop trip, Scan. */
@Composable
fun BuyShortcuts(onBought: () -> Unit, onTrip: () -> Unit, onScan: () -> Unit, onFree: () -> Unit = {}) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = onBought, modifier = Modifier.weight(1.3f)) { Text("🛒 Bought…", maxLines = 1) }
            OutlinedButton(onClick = onTrip, modifier = Modifier.weight(1f)) { Text("🧾 Trip", maxLines = 1) }
            OutlinedButton(onClick = onScan, modifier = Modifier.weight(0.8f)) { Text("📷", modifier = Modifier.semantics { contentDescription = "Scan barcode" }) }
        }
        TextButton(onClick = onFree) { Text("🎁 Got things for free? Add them here") }
    }
}
