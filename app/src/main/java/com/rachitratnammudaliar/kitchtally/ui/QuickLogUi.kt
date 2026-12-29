package com.rachitratnammudaliar.kitchtally.ui

import com.rachitratnammudaliar.kitchtally.domain.Insights
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.rachitratnammudaliar.kitchtally.data.Item
import com.rachitratnammudaliar.kitchtally.data.QuickLog
import com.rachitratnammudaliar.kitchtally.data.counting
import com.rachitratnammudaliar.kitchtally.data.toExtra
import com.rachitratnammudaliar.kitchtally.data.unitValue
import com.rachitratnammudaliar.kitchtally.domain.Categories
import com.rachitratnammudaliar.kitchtally.domain.Extras
import com.rachitratnammudaliar.kitchtally.domain.Heard
import com.rachitratnammudaliar.kitchtally.domain.Inventory
import com.rachitratnammudaliar.kitchtally.domain.Money
import com.rachitratnammudaliar.kitchtally.domain.Pantry
import com.rachitratnammudaliar.kitchtally.domain.Qty
import com.rachitratnammudaliar.kitchtally.domain.QuickTag
import com.rachitratnammudaliar.kitchtally.domain.StockStatus
import com.rachitratnammudaliar.kitchtally.domain.Voice
import com.rachitratnammudaliar.kitchtally.domain.VoiceItem
import java.time.DayOfWeek
import java.time.LocalDate

/* ============================ This week's two numbers ============================ */

/** Spent this week (everything bought + quick logs), how many things were consumed and what they were worth. */
data class WeekNumbers(val start: LocalDate, val groceriesMinor: Long, val extrasMinor: Long, val itemsUsed: Int, val quickLogs: Int, val consumedMinor: Long = 0) {
    val spentMinor: Long get() = groceriesMinor + extrasMinor
    val usedCount: Int get() = itemsUsed + quickLogs
}

@Composable
fun rememberWeekStart(vm: PantryViewModel, today: LocalDate, offset: Long = 0): LocalDate {
    val weekFirst by vm.weekStartDay.collectAsStateWithLifecycle()
    val weekAnchor by vm.weekAnchorDay.collectAsStateWithLifecycle()
    val anchor = weekAnchor.takeIf { it > 0 }?.let { LocalDate.ofEpochDay(it) }
    return Pantry.weekStart(today, DayOfWeek.of(weekFirst), anchor).minusWeeks(offset)
}

internal fun reportStart(state: PantryState, start: LocalDate): LocalDate =
    state.weekFresh?.takeIf { it in start..start.plusDays(6) } ?: start

internal fun reportLogs(state: PantryState, start: LocalDate): List<QuickLog> {
    val from = reportStart(state, start)
    val cutoff = state.weekCutoffMs
    val day = cutoff.takeIf { it > 0 }?.let {
        java.time.Instant.ofEpochMilli(it).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    }
    return state.quickLogs.filter { log ->
        val date = LocalDate.ofEpochDay(log.epochDay)
        date in from..start.plusDays(6) && !(date == day && log.createdAt < cutoff)
    }
}

fun weekNumbers(
    state: PantryState, start: LocalDate,
    lists: com.rachitratnammudaliar.kitchtally.domain.WeekLists.Summary =
        com.rachitratnammudaliar.kitchtally.domain.WeekLists.of(start, state.entriesByItem, state.weekFresh),
): WeekNumbers {
    val extras = reportLogs(state, start).map { it.toExtra() }
    return WeekNumbers(start, lists.paidMinor, Extras.totalMinor(extras), lists.used.size, extras.size, lists.usedWorthMinor)
}

/** The two numbers that matter, side by side. [big] on Weekly, compact on Pantry. */
@Composable
fun WeekNumbersCard(n: WeekNumbers, currency: String, big: Boolean, modifier: Modifier = Modifier, onSpent: (() -> Unit)? = null, onClick: (() -> Unit)? = null) {
    val c = MaterialTheme.colorScheme
    Card(
        modifier = modifier.fillMaxWidth().let { if (onClick != null) it.clickable(onClick = onClick) else it },
        shape = RoundedCornerShape(if (big) 28.dp else 22.dp),
        colors = CardDefaults.cardColors(containerColor = c.primaryContainer),
    ) {
      Column(Modifier.padding(horizontal = if (big) 20.dp else 16.dp, vertical = if (big) 18.dp else 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).let { if (onSpent != null) it.clickable(onClick = onSpent) else it }) {
                Text("Spent this week", style = MaterialTheme.typography.labelLarge, color = c.onPrimaryContainer)
                Text(Money.format(n.spentMinor, currency), style = if (big) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = c.onPrimaryContainer)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("Items used", style = MaterialTheme.typography.labelLarge, color = c.onPrimaryContainer)
                Text("${n.usedCount}", style = if (big) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = c.onPrimaryContainer)
            }
        }
        if (big) {
            Text(
                "Groceries ${Money.format(n.groceriesMinor, currency)} · Quick logs ${Money.format(n.extrasMinor, currency)}\n" +
                    "${n.itemsUsed} item${if (n.itemsUsed == 1) "" else "s"} from your pantry · ${n.quickLogs} quick log${if (n.quickLogs == 1) "" else "s"}",
                style = MaterialTheme.typography.bodySmall, color = c.onPrimaryContainer,
            )
        }
      }
    }
}

/** Weekly's top card: what you spent and what you consumed, each compared with last week. */
@Composable
fun WeekTotalsCard(n: WeekNumbers, last: WeekNumbers, currency: String) {
    val c = MaterialTheme.colorScheme
    val fmt = { m: Long -> Money.format(m, currency) }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = c.primaryContainer)) {
        Column(Modifier.padding(horizontal = 20.dp, vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row {
                Column(Modifier.weight(1f)) {
                    Text("Spent this week", style = MaterialTheme.typography.labelLarge, color = c.onPrimaryContainer)
                    Text(fmt(n.spentMinor), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = c.onPrimaryContainer)
                    com.rachitratnammudaliar.kitchtally.domain.WeekLists.compare(n.spentMinor, last.spentMinor, fmt)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = c.onPrimaryContainer)
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Consumed this week", style = MaterialTheme.typography.labelLarge, color = c.onPrimaryContainer)
                    Text(fmt(n.consumedMinor), style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold, color = c.onPrimaryContainer)
                    com.rachitratnammudaliar.kitchtally.domain.WeekLists.compare(n.consumedMinor, last.consumedMinor, fmt)?.let {
                        Text(it, style = MaterialTheme.typography.bodySmall, color = c.onPrimaryContainer)
                    }
                }
            }
            val diff = n.groceriesMinor - n.consumedMinor
            Text(
                "Groceries ${fmt(n.groceriesMinor)} · Quick logs ${fmt(n.extrasMinor)}\n" +
                    when {
                        diff > 0 -> "${fmt(diff)} more bought than used: your stock grew"
                        diff < 0 -> "${fmt(-diff)} more used than bought: eating from your stock"
                        else -> "Bought and used the same"
                    },
                style = MaterialTheme.typography.bodySmall, color = c.onPrimaryContainer,
            )
        }
    }
}

/* ============================ Voice ============================ */

/** Opens the phone's own voice typing (free, built into Android) and hands back what it heard. Null result = not available. */
@Composable
fun rememberVoiceInput(onHeard: (String) -> Unit, onUnavailable: () -> Unit): () -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull().orEmpty()
            if (text.isNotBlank()) onHeard(text)
        }
    }
    return {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "Say it: \"ate 2 eggs\", \"kebab outside 6 euros\"")
            .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        try {
            launcher.launch(intent)
        } catch (e: ActivityNotFoundException) {
            onUnavailable()
        }
    }
}

/* ============================ Log dialog ============================ */

private enum class LogKind(val label: String) { QUICK("⚡ Quick"), USE("➖ Used"), BUY("🛒 Bought"), THROW("🗑️ Thrown") }

/**
 * One place to log anything by voice or by typing: a quick log (food that isn't an item), a use or a purchase.
 * What was heard fills the boxes; nothing is saved until you tap Log it.
 */
@Composable
fun LogDialog(
    vm: PantryViewModel,
    state: PantryState,
    currency: String,
    snackbar: SnackbarHostState,
    heard: String,
    voiceMissing: Boolean,
    onMic: (() -> Unit)?,
    startThrow: Boolean = false,
    onDismiss: () -> Unit,
) {
    val scope = rememberCoroutineScope()
    // The dialog has its own window, so its keyboard is put away from inside it (set below).
    val hideKeyboard = remember { mutableStateOf<() -> Unit>({}) }
    var said by rememberSaveable { mutableStateOf(heard) }
    var kind by rememberSaveable { mutableStateOf(if (startThrow) LogKind.THROW else LogKind.QUICK) }
    var itemId by rememberSaveable { mutableStateOf(0L) }
    var amount by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var shared by rememberSaveable { mutableStateOf(false) }
    var free by rememberSaveable { mutableStateOf(false) }
    var reason by rememberSaveable { mutableStateOf("") }
    var brand by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf(QuickTag.EATING_OUT) }
    var note by rememberSaveable { mutableStateOf("") }
    var picking by rememberSaveable { mutableStateOf(false) }
    var search by rememberSaveable { mutableStateOf("") }
    var understood by rememberSaveable { mutableStateOf("") }
    val item = state.item(itemId)

    fun showAmount(q: Double?, it: Item?): String {
        if (q == null) return ""
        val shown = if (it?.unitValue()?.isLevel == true) q * 100 else q
        return Qty.round(shown).toString().removeSuffix(".0")
    }

    fun fill(text: String) {
        // Put the keyboard away so Log it is in view.
        hideKeyboard.value()
        val h = Voice.parse(text, state.items.map { VoiceItem(it.id, it.name, it.unitValue()) }) ?: return
        when (h) {
            is Heard.Use -> {
                kind = LogKind.USE; itemId = h.itemId; shared = h.shared
                val remaining = state.stock(h.itemId)
                val n = text.lowercase()
                val portion = when {
                    h.amount == null && ("remaining" in n || "finished" in n || "all of" in n) -> remaining
                    "half my" in n || "half of my" in n -> remaining / 2
                    "quarter of my" in n -> remaining / 4
                    else -> h.amount
                }
                amount = showAmount(portion, state.item(h.itemId))
                understood = "Use of ${state.item(h.itemId)?.name}"
            }
            is Heard.Buy -> {
                kind = LogKind.BUY; itemId = h.itemId; free = h.free
                amount = showAmount(h.amount, state.item(h.itemId))
                price = h.priceMinor?.let { Money.minorToInput(it) }.orEmpty()
                understood = (if (h.free) "Got for free: " else "Purchase of ") + "${state.item(h.itemId)?.name}"
            }
            is Heard.Throw -> {
                kind = LogKind.THROW; itemId = h.itemId; reason = h.reason
                amount = showAmount(h.amount, state.item(h.itemId))
                understood = "Thrown away: ${state.item(h.itemId)?.name}"
            }
            is Heard.Quick -> {
                kind = LogKind.QUICK; tag = h.tag; note = h.note
                price = h.priceMinor?.let { Money.minorToInput(it) }.orEmpty()
                understood = "Quick log: ${h.tag.label.lowercase()}"
            }
        }
    }
    LaunchedEffect(heard) {
        if (heard.isNotBlank()) { said = heard; fill(heard) }
        // Some phones pop the keyboard up when the box opens; after voice it would cover Log it.
        repeat(3) {
            kotlinx.coroutines.delay(300)
            if (heard.isNotBlank()) hideKeyboard.value()
        }
    }

    val priceMinor = price.takeIf { it.isNotBlank() }?.let { Money.parseToMinor(it) }
    val priceBad = price.isNotBlank() && priceMinor == null
    val amountValue = amount.takeIf { it.isNotBlank() }?.let { Qty.parse(it) }?.let { if (item?.unitValue()?.isLevel == true) it / 100 else it }
    val amountBad = amount.isNotBlank() && (amountValue == null || amountValue <= 0)
    val stock = item?.let { state.stock(it.id) } ?: 0.0
    val exceedsStock = (kind == LogKind.USE || kind == LogKind.THROW) && amountValue != null && amountValue > stock
    val canLog = when (kind) {
        LogKind.QUICK -> !priceBad
        LogKind.USE, LogKind.THROW -> item != null && !picking && !amountBad && !exceedsStock && stock > 0
        LogKind.BUY -> item != null && !picking && !amountBad && !priceBad
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (onMic != null) "Log something" else when (kind) { LogKind.QUICK -> "Quick log"; LogKind.USE -> "Used"; LogKind.BUY -> "Bought"; LogKind.THROW -> "Thrown away" }) },
        text = {
            val focus = LocalFocusManager.current
            val keyboard = LocalSoftwareKeyboardController.current
            SideEffect { hideKeyboard.value = { focus.clearFocus(); keyboard?.hide() } }
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                if (onMic != null) OutlinedTextField(
                    value = said,
                    onValueChange = { said = it.take(120) },
                    placeholder = { Text("Say or type: ate 2 eggs") },
                    trailingIcon = { IconButton(onClick = { onMic() }) { Text("🎤", modifier = Modifier.semantics { contentDescription = "Say it" }) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { fill(said) }),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                if (onMic != null && voiceMissing) Hint("Voice typing isn't set up on this phone. Type it instead, or turn on Google voice typing in your keyboard settings.", error = true)
                if (onMic != null) Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (understood.isNotEmpty()) "Understood: $understood. Check it below." else "Fill in the boxes below, or say it and they fill in themselves.",
                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f),
                    )
                    if (said.isNotBlank()) TextButton(onClick = { fill(said) }) { Text("Fill in") }
                }
                if (onMic != null) HorizontalDivider()
                // Opened from a section, it already knows what you're logging; the choice only shows for the general box.
                if (onMic != null) ChipRow(LogKind.entries, kind, { it.label }, { kind = it })
                if (kind == LogKind.QUICK) {
                    Text("For food that isn't in your pantry: a meal outside, a snack. It's never added as an item.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    TagChips(tag) { tag = it }
                    OutlinedTextField(value = note, onValueChange = { note = it.take(60) }, label = { Text("What was it? (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    NumberField(price, { price = it }, "Cost (optional)", isError = priceBad, error = "Type a price like 6.50", placeholder = "0.00")
                } else {
                    if (item == null || picking) {
                        OutlinedTextField(value = search, onValueChange = { search = it.take(40) }, label = { Text("Which item?") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        val matches = state.items.filter { search.isBlank() || Insights.matches(it.name, search) }.sortedBy { it.name.lowercase() }.take(6)
                        Column {
                            matches.forEach { m ->
                                Row(Modifier.fillMaxWidth().clickable { if (itemId != m.id && itemId != 0L) { amount = ""; price = ""; free = false }; itemId = m.id; picking = false; search = ""; brand = "" }.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text("${Categories.emojiFor(m.category)}  ${m.name}", modifier = Modifier.weight(1f))
                                    Text(m.unitValue().leftLabel(state.stock(m.id)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (matches.isEmpty()) Hint("No item with that name. Use Quick log instead.")
                        }
                    } else {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text(item.unitValue().leftLabel(stock), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            TextButton(onClick = { picking = true }) { Text("Change") }
                        }
                        val unit = item.unitValue()
                        NumberField(
                            amount, { amount = it },
                            if (unit.isLevel) "How much, in % (optional)" else "How many ${unit.plural} (optional)",
                            isError = amountBad || exceedsStock, error = if (exceedsStock) "Only ${unit.label(stock)} left" else "Type a number",
                            placeholder = when (kind) {
                                LogKind.USE -> "one tap: ${unit.label(item.step)}"
                                LogKind.THROW -> "all of it: ${unit.label(stock)}"
                                else -> "usual amount"
                            },
                        )
                        if (kind == LogKind.USE && stock > 0) {
                            ChipRow(Insights.portions(state.entries(item.id),stock),amountValue,
                                { if (it == stock) "All" else unit.label(it) }, { amount = showAmount(it,item) })
                        }
                        val brands = com.rachitratnammudaliar.kitchtally.domain.Brands.names(state.entries(item.id))
                        if (kind == LogKind.BUY || (kind == LogKind.USE && brands.isNotEmpty())) {
                            if (brands.isNotEmpty()) {
                                Text(if (kind == LogKind.USE) "Which one?" else "Brand", style = MaterialTheme.typography.labelLarge)
                                ChipRow(brands, brands.firstOrNull { it.equals(brand, ignoreCase = true) }, { it }, { hideKeyboard.value(); brand = if (brand.equals(it, ignoreCase = true)) "" else it })
                            }
                            if (kind == LogKind.BUY) OutlinedTextField(
                                value = brand, onValueChange = { brand = it.take(30) }, label = { Text("Brand or type (optional)") }, singleLine = true,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done), keyboardActions = KeyboardActions(onDone = { hideKeyboard.value() }),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (kind == LogKind.USE && canLog) {
                            val q = Pantry.useAmount(amountValue ?: item.step, stock)
                            val cost = remember(state, item.id, q, brand) {
                                val preview = com.rachitratnammudaliar.kitchtally.domain.Entry(
                                    com.rachitratnammudaliar.kitchtally.domain.EventType.USED,
                                    LocalDate.now(), q, createdAt = Long.MAX_VALUE, brand = brand)
                                com.rachitratnammudaliar.kitchtally.domain.BatchCosts(state.entries(item.id) + preview)
                                    .uses.firstOrNull { it.entry === preview }?.worth
                            }
                            Hint("${unit.label(q)} · " + (cost?.let { Money.format(it, currency) } ?: "Price unknown") +
                                " · ${unit.label(Qty.round(stock - q))} left")
                        }
                        if (kind == LogKind.THROW) {
                            if (stock <= 0) Hint("None left to throw away.", error = true)
                            Text("Why?", style = MaterialTheme.typography.labelLarge)
                            ChipRow(com.rachitratnammudaliar.kitchtally.domain.Waste.reasons, com.rachitratnammudaliar.kitchtally.domain.Waste.reasons.firstOrNull { it == reason }, { it }, { reason = if (reason == it) "" else it })
                            Hint("Goes in Thrown away on Weekly, not in what you used.")
                        } else if (kind == LogKind.USE) {
                            if (stock <= 0) Hint("None left to use. Log a purchase first, or use Quick log.", error = true)
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { shared = !shared }) {
                                Checkbox(checked = shared, onCheckedChange = { shared = it })
                                Text("Shared with friends")
                            }
                        } else {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.clickable { free = !free }) {
                                Checkbox(checked = free, onCheckedChange = { free = it })
                                Text("🎁 Got for free")
                            }
                            NumberField(price, { price = it }, if (free) "Worth about (optional)" else "Price paid (optional)", isError = priceBad, error = "Type a price like 2.89", placeholder = if (free) "only for Inventory" else "last price")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = canLog, onClick = {
                onDismiss()
                val done: (String, () -> Unit) -> Unit = { m, u -> scope.undoSnackbar(snackbar, m, u) }
                when (kind) {
                    LogKind.QUICK -> vm.addQuickLog(priceMinor, tag, note, onDone = done)
                    LogKind.USE -> item?.let { thing ->
                        if (brand.isNotBlank()) vm.useBrand(thing, brand, shared, amountValue) { id, q -> done("${if (shared) "Shared" else "Used"} ${thing.unitValue().label(q)} of ${thing.name} ($brand)") { vm.undo(id) } }
                        else vm.useAmount(state, thing, amountValue, shared, done)
                    }
                    LogKind.THROW -> item?.let { thing ->
                        val q = (amountValue ?: stock).coerceAtMost(stock)
                        vm.throwAway(thing.id, q, reason) { id -> scope.undoSnackbar(snackbar, "Threw away ${thing.unitValue().label(q)} of ${thing.name}") { vm.undo(id) } }
                    }
                    LogKind.BUY -> item?.let { vm.buy(state, it, amountValue, priceMinor, null, false, free = free, valueMinor = if (free) priceMinor else null, brand = brand, onDone = done) }
                }
            }) { Text("Log it") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

/** Fix or delete a quick log from Weekly. */
@Composable
fun EditQuickLogDialog(log: QuickLog, currency: String, onDismiss: () -> Unit, onSave: (QuickLog) -> Unit, onDelete: () -> Unit) {
    var tag by remember { mutableStateOf(QuickTag.fromName(log.tag)) }
    var note by remember { mutableStateOf(log.note) }
    var price by remember { mutableStateOf(log.amountMinor?.let { Money.minorToInput(it) }.orEmpty()) }
    val minor = price.takeIf { it.isNotBlank() }?.let { Money.parseToMinor(it) }
    val bad = price.isNotBlank() && minor == null
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Quick log") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                TagChips(tag) { tag = it }
                OutlinedTextField(value = note, onValueChange = { note = it.take(60) }, label = { Text("What was it?") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                NumberField(price, { price = it }, "Cost ($currency)", isError = bad, error = "Type a price like 6.50")
            }
        },
        confirmButton = { TextButton(enabled = !bad, onClick = { onSave(log.copy(tag = tag.name, note = note, amountMinor = minor)) }) { Text("Save") } },
        dismissButton = {
            Row {
                TextButton(onClick = onDelete) { Text("Delete", color = MaterialTheme.colorScheme.error) }
                TextButton(onClick = onDismiss) { Text("Cancel") }
            }
        },
    )
}

/** The four kinds of quick log, two per row so the names fit. */
@Composable
private fun TagChips(selected: QuickTag, onSelect: (QuickTag) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(0.dp)) {
        QuickTag.entries.chunked(2).forEach { pair ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEach { t -> FilterChip(selected = selected == t, onClick = { onSelect(t) }, label = { Text("${t.emoji} ${t.label}", maxLines = 1) }, modifier = Modifier.weight(1f)) }
            }
        }
    }
}

/** One quick log as a row on Weekly. */
@Composable
fun QuickLogRow(log: QuickLog, currency: String, onClick: () -> Unit) {
    val tag = QuickTag.fromName(log.tag)
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer)) {
        Row(Modifier.padding(horizontal = 14.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tag.emoji, style = MaterialTheme.typography.titleLarge)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(log.note.ifBlank { tag.label }, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    tag.label + " · " + LocalDate.ofEpochDay(log.epochDay).dayOfWeek.getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.getDefault()),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Text(log.amountMinor?.let { Money.format(it, currency) } ?: "no cost", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
        }
    }
}

/* ============================ Inventory ============================ */

private const val INV_ALL = ""
private const val INV_LONG = "long"
private const val INV_EVERYDAY = "everyday"

/** Everything you have at home and what it's worth, by type. */
@Composable
fun InventoryScreen(state: PantryState, today: LocalDate, currency: String, onOpen: (Long) -> Unit, modifier: Modifier, kitValues: Map<String, Long> = emptyMap()) {
    fun kitValue(kit: String): Long? = kitValues.entries.firstOrNull { it.key.equals(kit, ignoreCase = true) }?.value
    var filter by rememberSaveable { mutableStateOf(INV_ALL) }
    val all = state.items.filter { state.stock(it.id) > 0 }.map { item ->
        val low = Pantry.status(state.entries(item.id), item.counting(), today) != StockStatus.OK
        val kit = item.groupName.takeIf { it.isNotBlank() }
        // A kit with its own value counts as that value; its things aren't priced one by one.
        val worth = if (kit != null && kitValue(kit) != null) null
        else Inventory.worthMinor(state.entries(item.id), state.stock(item.id))
        Inventory.Line(item.id, kit?.let { "📁 $it" } ?: item.category, worth, state.isLong(item.id), low)
    }
    val valuedKits = all.map { it.category }.filter { it.startsWith("📁 ") }.distinct().mapNotNull { c -> kitValue(c.removePrefix("📁 "))?.let { c to it } }.toMap()
    val kitLong = valuedKits.keys.associateWith { c -> all.filter { it.category == c }.all { it.long } }
    val base = Inventory.summary(all)
    val summary = base.copy(
        totalMinor = base.totalMinor + valuedKits.values.sum(),
        longMinor = base.longMinor + valuedKits.filterKeys { kitLong[it] == true }.values.sum(),
        everydayMinor = base.everydayMinor + valuedKits.filterKeys { kitLong[it] != true }.values.sum(),
        unpriced = all.count { it.worthMinor == null && it.category !in valuedKits },
    )
    // Food, Medical, Household…: each item by its own type; a kit by the type of its things.
    val itemKind = state.items.associate { it.id to com.rachitratnammudaliar.kitchtally.domain.Kinds.of(it.category) }
    val kindOf = { l: Inventory.Line -> itemKind[l.itemId] ?: com.rachitratnammudaliar.kitchtally.domain.Kinds.OTHER }
    val kindTotals = com.rachitratnammudaliar.kitchtally.domain.Kinds.order.associateWith { k ->
        all.filter { kindOf(it) == k }.sumOf { it.worthMinor ?: 0L } +
            valuedKits.filterKeys { c -> all.firstOrNull { it.category == c }?.let(kindOf) == k }.values.sum()
    }.filter { (k, v) -> v > 0 || all.any { kindOf(it) == k } }
    var query by rememberSaveable { mutableStateOf("") }
    val shown = when {
        filter == INV_LONG -> all.filter { it.long }
        filter == INV_EVERYDAY -> all.filter { !it.long }
        filter.startsWith("kind:") -> all.filter { kindOf(it) == filter.removePrefix("kind:") }
        else -> all
    }
    val groups = Inventory.byCategory(shown.filter { query.isBlank() || Insights.matches(state.item(it.itemId)?.name.orEmpty(),query) }).sortedByDescending { (c, l) -> valuedKits[c] ?: l.sumOf { it.worthMinor ?: 0L } }

    LazyColumn(modifier, contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        item(key = "find-stock") {
            OutlinedTextField(query, { query = it.take(50) }, label = { Text("Find in inventory") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            if (query.isNotBlank() && groups.isEmpty()) Hint("No matching stock in this filter.")
        }
        item(key = "hero") {
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(28.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)) {
                val on = MaterialTheme.colorScheme.onTertiaryContainer
                Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Estimated value of everything at home", style = MaterialTheme.typography.labelLarge, color = on)
                    Text(Money.format(summary.totalMinor, currency), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.Bold, color = on)
                    Text("${summary.count} item${if (summary.count == 1) "" else "s"} in stock", style = MaterialTheme.typography.bodyMedium, color = on)
                    Spacer(Modifier.padding(top = 4.dp))
                    // One total per type, two per row. Tap one to see only that type.
                    kindTotals.entries.chunked(2).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            row.forEach { (k, v) ->
                                StatTile(Money.format(v, currency), "${com.rachitratnammudaliar.kitchtally.domain.Kinds.emoji[k]} $k", Modifier.weight(1f)) { filter = "kind:$k" }
                            }
                            if (row.size == 1) Spacer(Modifier.weight(1f))
                        }
                    }
                    if (summary.unpriced > 0) Text("${summary.unpriced} without a price aren't counted. Tap one, open its purchase and add what it's worth.", style = MaterialTheme.typography.bodySmall, color = on)
                }
            }
        }
        item(key = "chips") {
            ChipRow(
                listOf(INV_ALL, INV_EVERYDAY, INV_LONG) + kindTotals.keys.map { "kind:$it" }, filter,
                { when { it == INV_LONG -> "🪥 Long-lasting"; it == INV_EVERYDAY -> "🔁 Everyday"; it.startsWith("kind:") -> it.removePrefix("kind:"); else -> "All" } },
                { filter = it },
            )
        }
        if (groups.isEmpty()) {
            item(key = "empty") {
                Text(
                    if (all.isEmpty()) "Nothing in stock yet. Tap + on an item when you buy it." else "Nothing here.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(24.dp),
                )
            }
        }
        groups.forEach { (category, lines) ->
            item(key = "c-$category") {
                Row(Modifier.padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (category.startsWith("📁 ")) category else "${Categories.emojiFor(category)}  $category", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, modifier = Modifier.weight(1f))
                    Text(Money.format(valuedKits[category] ?: lines.sumOf { it.worthMinor ?: 0L }, currency) + if (valuedKits.containsKey(category)) " (kit)" else "", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                }
            }
            lines.forEach { line ->
                val item = state.item(line.itemId) ?: return@forEach
                item(key = "i-${line.itemId}") {
                    Card(onClick = { onOpen(item.id) }, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(20.dp)) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            ItemImage(item.name, item.photoFile, size = 42.dp, category = item.category)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Text(item.unitValue().leftLabel(state.stock(item.id)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(line.worthMinor?.let { Money.format(it, currency) } ?: if (line.category in valuedKits) "in kit" else "no price", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium,
                                color = if (line.worthMinor == null) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }
    }
}
